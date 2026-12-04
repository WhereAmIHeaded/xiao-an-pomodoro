import { useCallback, useEffect, useRef, useState } from "react";
import { api, ApiError } from "./services/api";
import type { Session } from "./services/api";
import { dateKey } from "./time";

const MAX_MILLIS = 9_007_199_254;
export interface Draft extends Session {
  draftId: string;
  pending?: ReturnType<typeof payload>;
}
export function snapshot(s: Draft, anchor: number, now: number): Draft {
  const delta = s.lifecycle === "RUNNING" ? Math.max(0, now - anchor) * 1e6 : 0;
  return { ...s, studyNanos: s.studyNanos + delta,
    sessionTasks: s.sessionTasks.map(t => ({ ...t, studyNanos: t.studyNanos + (t.taskId === s.taskId ? delta : 0) })) };
}
export function adjust(s: Draft, deltaMillis: number): Draft {
  if (!Number.isSafeInteger(deltaMillis)) throw new Error("Duration must be a whole number of milliseconds.");
  const studyNanos = Math.max(0, s.studyNanos + deltaMillis * 1e6);
  if (studyNanos / 1e6 > MAX_MILLIS)
    throw new Error("Session duration must stay within 104 days.");
  const times = s.sessionTasks.map(t => ({ ...t }));
  const delta = studyNanos - s.studyNanos;
  if (delta >= 0) {
    const active = times.find(t => t.taskId === s.taskId);
    if (active) active.studyNanos += delta;
  } else {
    // Remove time from the active task first, then earlier tasks as needed.
    let remaining = -delta;
    const ordered = [...times.filter(t => t.taskId === s.taskId), ...times.filter(t => t.taskId !== s.taskId).reverse()];
    for (const task of ordered) {
      const reduction = Math.min(remaining, task.studyNanos);
      task.studyNanos -= reduction;
      remaining -= reduction;
    }
  }
  return { ...s, studyNanos, sessionTasks: times };
}
export function payload(s: Draft) {
  return { submissionId: s.draftId, studyDate: s.studyDate, studyMillis: Math.floor(s.studyNanos / 1e6),
    message: s.message, studyStatus: s.studyStatus,
    tasks: s.sessionTasks.map(t => ({ taskId: t.taskId, studyMillis: Math.floor(t.studyNanos / 1e6) })) };
}
export function useLocalTimer(userId?: number) {
  const [session, setSession] = useState<Session | null>(null);
  const [received, setReceived] = useState(() => Date.now());
  const [blocked, setBlocked] = useState(true);
  const [storageError, setStorageError] = useState("");
  const state = useRef<{ s: Session | null; anchor: number }>({ s: null, anchor: 0 });
  const owner = useRef(false);
  const key = userId ? `xiaoan:timer:v1:${userId}` : "";
  const persist = useCallback((s: Session | null) => {
    if (!key || !owner.current) throw new Error("This timer is controlled by another tab. Close that tab to continue.");
    if (s && "draftId" in s && s.lifecycle !== "ENDED") localStorage.setItem(key, JSON.stringify(s));
    else localStorage.removeItem(key);
  }, [key]);
  const receive = useCallback((s: Session | null) => {
    persist(s); // Storage failures must be visible; never silently discard a draft.
    const anchor = Date.now(); state.current = { s, anchor }; setSession(s); setReceived(anchor);
  }, [persist]);
  const current = useCallback(() => {
    const { s, anchor } = state.current;
    return s && "draftId" in s ? snapshot(s as Draft, anchor, Date.now()) : s;
  }, []);
  useEffect(() => {
    state.current = { s: null, anchor: Date.now() };
    let cancelled = false;
    queueMicrotask(() => { if (!cancelled) { setSession(null); setBlocked(true); setStorageError(""); } });
    if (!key) return () => { cancelled = true; };
    let release: (() => void) | undefined;
    const channel = typeof BroadcastChannel !== "undefined" ? new BroadcastChannel(key) : null;
    const acquire = async () => {
      if (owner.current || cancelled) return;
      await navigator.locks.request(key, { ifAvailable: true }, async lock => {
        if (!lock || cancelled) return;
        owner.current = true; setBlocked(false);
        try {
          const raw = localStorage.getItem(key);
          if (raw) {
            const draft = JSON.parse(raw) as Draft;
            if (!draft.draftId || !Array.isArray(draft.sessionTasks) || !Number.isFinite(draft.studyNanos) || draft.studyNanos < 0)
              throw new Error("The local timer draft is invalid. It has been preserved for recovery.");
            receive({ ...draft, lifecycle: "PAUSED" });
          }
        } catch (e) { setStorageError(String(e)); setBlocked(true); owner.current = false; }
        await new Promise<void>(resolve => { release = resolve; });
        owner.current = false; if (!cancelled) channel?.postMessage("released");
      });
    };
    if (!navigator.locks || typeof BroadcastChannel === "undefined") {
      queueMicrotask(() => { if (!cancelled) setStorageError("This browser needs Web Locks and BroadcastChannel to safely use the timer."); });
      return () => { cancelled = true; channel?.close(); };
    }
    void acquire(); if (channel) channel.onmessage = () => { void acquire(); };
    const save = () => {
      if (!owner.current) return;
      try { persist(current()); setStorageError(""); }
      catch (e) { setStorageError(`Draft could not be saved: ${String(e)}`); }
    };
    const interval = setInterval(() => { if (owner.current) save(); else void acquire(); }, 1000);
    window.addEventListener("pagehide", save); document.addEventListener("visibilitychange", save);
    return () => {
      save(); cancelled = true; clearInterval(interval); window.removeEventListener("pagehide", save);
      document.removeEventListener("visibilitychange", save); release?.(); channel?.close(); owner.current = false;
    };
  }, [key, receive, current, persist]);
  function editable(): Draft {
    const s = current() as Draft | null;
    if (!s?.draftId || s.lifecycle === "ENDED") throw new Error("Start a timer first.");
    if (s.pending) throw new Error("This draft is waiting for save confirmation. Use Finish to retry saving it.");
    return s;
  }
  return { session, received, blocked, storageError, receive, current,
    start: async (taskId?: number): Promise<Session> => {
      if (state.current.s && state.current.s.lifecycle !== "ENDED") throw new Error("A draft already exists.");
      const s: Draft = { id: 0, draftId: crypto.randomUUID(), lifecycle: "RUNNING", studyDate: dateKey(new Date()),
        startingTime: "", finishingTime: null, pausedAt: null, studyNanos: 0, pauseNanos: 0,
        message: null, studyStatus: null, taskId: taskId ?? null,
        sessionTasks: taskId ? [{ id: taskId, taskId, studyNanos: 0, pauseNanos: 0, startingTime: "", finishingTime: null }] : [] };
      return s;
    },
    action: async (_id: number, action: string, body?: { taskId?: number | null }): Promise<Session> => {
      const s = editable();
      if (action === "pause") s.lifecycle = "PAUSED";
      else if (action === "resume") s.lifecycle = "RUNNING";
      else if (action === "switch-task") {
        s.taskId = body?.taskId ?? null;
        if (s.taskId && !s.sessionTasks.some(t => t.taskId === s.taskId))
          s.sessionTasks.push({ id: s.taskId, taskId: s.taskId, studyNanos: 0, pauseNanos: 0, startingTime: "", finishingTime: null });
      }
      return s;
    },
    adjust: (millis: number, absolute = false) => {
      const s = editable(); receive(adjust(s, absolute ? millis - Math.floor(s.studyNanos / 1e6) : millis));
    },
    freeze: () => { const s = current(); if (s && s.lifecycle !== "ENDED") receive({ ...s, lifecycle: "PAUSED" }); },
    finish: async (message: string, studyStatus: Session["studyStatus"]): Promise<Session> => {
      let s = current() as Draft;
      if (!s?.draftId) throw new Error("No draft to save.");
      if (!s.pending) {
        s = { ...s, lifecycle: "PAUSED", message, studyStatus };
        s.pending = payload(s); receive(s); // Freeze the exact request before sending.
      }
      let result: Session;
      try { result = await api.submission(s.draftId); }
      catch (e) { if (!(e instanceof ApiError) || e.status !== 404) throw e; result = await api.save(s.pending); }
      receive(result); return result;
    },
  };
}
