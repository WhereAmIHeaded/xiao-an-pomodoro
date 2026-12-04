import { useCallback, useEffect, useRef, useState } from "react";
import type { ButtonHTMLAttributes, FormEvent, ReactNode } from "react";
import {
  ArrowRight,
  BookOpen,
  Check,
  ChevronRight,
  CircleHelp,
  Clock3,
  Focus,
  Leaf,
  LoaderCircle,
  LogOut,
  Mail,
  Pause,
  Play,
  Square,
  Timer,
  ListTodo,
  X,
} from "lucide-react";
import { expiresAt, restoreLogin, rememberLogin } from "./authStorage";
import { api, setToken } from "./services/api";
import type { Login, Rating, Session } from "./services/api";
import {
  dateKey,
  elapsed,
  formatDuration,
} from "./time";
import "./App.css";
import { useLocalTimer } from "./localTimer";
import { focusTasks } from "./tasks";
import type { TaskStatus } from "./services/workspace";
import { workspace } from "./services/workspace";
import type { TaskInfo, CalendarInfo, TaskDetails } from "./services/workspace";
import {
  StudyCalendar,
  TaskShelf,
  TaskDropZone,
  DaySessions,
  TaskRecords,
  TaskHistory,
  SegmentEditor,
} from "./components/Workspace";

const positiveId = (value: string) => {
  const n = Number(value);
  if (!Number.isSafeInteger(n) || n <= 0)
    throw new Error("Enter a positive, whole-number ID.");
  return n;
};
function Button({
  children,
  className = "",
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement>) {
  return (
    <button className={`button ${className}`} {...props}>
      {children}
    </button>
  );
}
function Modal({
  title,
  children,
  close,
}: {
  title: string;
  children: ReactNode;
  close: () => void;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const d = ref.current!;
    d.showModal();
    return () => d.close();
  }, []);
  return (
    <dialog
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        close();
      }}
      aria-label={title}
    >
      <div className="modal-head">
        <h2>{title}</h2>
        <button className="icon-button" onClick={close} aria-label="Close">
          <X size={20} />
        </button>
      </div>
      {children}
    </dialog>
  );
}
function App() {
  const [auth, setAuth] = useState<Login | null>(() => { const saved = restoreLogin(); setToken(saved?.jwtToken ?? null); return saved; });
  const [authMode, setAuthMode] = useState<"login" | "register" | null>(null);
  const [tab, setTab] = useState("focus");
  const localTimer = useLocalTimer(auth?.user.userId);
  const { session, received, receive } = localTimer;
  const [now, setNow] = useState(() => Date.now());
  const [busy, setBusy] = useState(false);
  const loading = localTimer.blocked && !!auth;
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [modal, setModal] = useState<"end" | "edit" | "delete" | "task" | null>(
    null,
  );
  const [editRecord, setEditRecord] = useState<Session | null>(null);
  const [taskId, setTaskId] = useState("");
  const [tasks, setTasks] = useState<TaskInfo[]>([]);
  const [hiddenCompletedIds, setHiddenCompletedIds] = useState<Set<number>>(new Set());
  const resetShelf = useRef(true);
  function refreshTaskShelf() {
    resetShelf.current = true;
    setHiddenCompletedIds(previous => new Set([...previous, ...tasks.filter(t => t.status === "COMPLETED").map(t => t.id)]));
  }
  const [calendar, setCalendar] = useState<CalendarInfo>({
    days: [],
    currentStreak: 0,
    longestStreak: 0,
  });
  const [selectedDate, setSelectedDate] = useState(() => dateKey(new Date()));
  const [recordDateChosen, setRecordDateChosen] = useState(false);
  const [daySessions, setDaySessions] = useState<Session[]>([]);
  const [workspaceLoading, setWorkspaceLoading] = useState(false);
  const [workspaceError, setWorkspaceError] = useState("");
  const [revision, setRevision] = useState(0);
  const [taskEditor, setTaskEditor] = useState<{task: TaskInfo; kind: "edit" | "delete"} | null>(null);
  const [taskName, setTaskName] = useState("");
  const [jumpSession, setJumpSession] = useState<number | null>(null);
  const [taskDetails, setTaskDetails] = useState<TaskDetails | null>(null);

  const [message, setMessage] = useState("");
  const [rating, setRating] = useState<Rating | "">("");
  const [durationEdit, setDurationEdit] = useState<{hours: string; minutes: string; seconds: string; resume: boolean} | null>(null);
  const newRecordId = useRef(crypto.randomUUID());
  const [contactType, setContactType] = useState(false);
  const locked = useRef(false);
  const signout = useCallback(() => {
    rememberLogin(null);
    setToken(null);
    setAuth(null);
    setTasks([]);
    resetShelf.current = true;
    setHiddenCompletedIds(new Set());
    setCalendar({ days: [], currentStreak: 0, longestStreak: 0 });
    setDaySessions([]);
    setTaskDetails(null);
    setTaskEditor(null);
    setModal(null);
    setEditRecord(null);
    setTaskId("");

    setTab("focus");
  }, []);
  useEffect(() => {
    const tick = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(tick);
  }, []);
  useEffect(() => {
    const expired = () => {
      signout();
      setError("Your sign-in expired. Please sign in again.");
      setAuthMode("login");
    };
    window.addEventListener("auth-expired", expired);
    return () => window.removeEventListener("auth-expired", expired);
  }, [signout]);
  useEffect(() => {
    if (!auth) return;
    const remaining = expiresAt(auth.jwtToken) - Date.now();
    const timer = setTimeout(() => window.dispatchEvent(new Event("auth-expired")), Math.max(0, remaining));
    return () => clearTimeout(timer);
  }, [auth]);
  async function run(action: () => Promise<void>) {
    if (locked.current) return;
    locked.current = true;
    setBusy(true);
    setError("");
    setNotice("");
    try {
      await action();
      setRevision((v) => v + 1);
    } catch (e) {
      setError(e instanceof Error ? e.message : "Something went wrong.");
    } finally {
      locked.current = false;
      setBusy(false);
    }
  }
  useEffect(() => {
    if (!auth) return;
    let cancelled = false;
    const load = async () => {
      setWorkspaceLoading(true);
      setWorkspaceError("");
      try {
        const [taskList, dates, records] = await Promise.all([
          workspace.tasks(),
          workspace.calendar(),
          workspace.day(selectedDate),
        ]);
        if (!cancelled) {
          setTasks(taskList);
          if (resetShelf.current) {
            setHiddenCompletedIds(previous => new Set([...previous, ...taskList.filter(t => t.status === "COMPLETED").map(t => t.id)]));
            resetShelf.current = false;
          }
          setCalendar(dates);
          setDaySessions(records);
        }
      } catch (e) {
        if (!cancelled)
          setWorkspaceError(
            e instanceof Error ? e.message : "Could not load your workspace.",
          );
      } finally {
        if (!cancelled) setWorkspaceLoading(false);
      }
    };
    void load();
    const timer = setInterval(() => {
      if (!document.hidden && !locked.current) void load();
    }, 30000);
    return () => {
      cancelled = true;
      clearInterval(timer);
    };
  }, [auth, selectedDate, revision]);
  useEffect(() => {
    if (tab !== "records" || workspaceLoading || jumpSession === null) return;
    const element = document.getElementById(`session-${jumpSession}`);
    if (element) { element.scrollIntoView({behavior: "smooth", block: "center"}); element.focus({preventScroll: true}); }
  }, [tab, workspaceLoading, daySessions, jumpSession]);
  function open(kind: typeof modal) {
    if (kind === "end") localTimer.freeze();
    setEditRecord(null);
    setError("");
    setMessage(session?.message ?? "");
    setRating(session?.studyStatus ?? "");
    setModal(kind);
  }
  const modalSession = editRecord ?? session;
  const live = session && session.lifecycle !== "ENDED";
  const times = elapsed(live ? session : null, received, now);
  const requireAuth = () => {
    if (!auth) {
      setAuthMode("login");
      return false;
    }
    return true;
  };
  async function submitAuth(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    await run(async () => {
      const password = String(f.get("password"));
      if (new TextEncoder().encode(password).length > 72)
        throw new Error("Password must be at most 72 UTF-8 bytes.");
      if (authMode === "register") {
        await api.register({
          name: f.get("name"),
          email: f.get("email"),
          password,
          mobileNumber: f.get("mobileNumber") || null,
        });
        setAuthMode("login");
        setNotice("Account created. Sign in to begin.");
        return;
      }
      const result = await api.login(String(f.get("email")), password);
      rememberLogin(result);
      setToken(result.jwtToken);
      setAuth(result);
      setAuthMode(null);
      setNotice("Welcome back. Your space is ready.");
    });
  }
  async function submitEdit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const target = editRecord ?? session;
    if (!target) return;
    await run(async () => {
      let result: Session;
      if (modal === "end") {
        result = await localTimer.finish(message, rating || null);
        refreshTaskShelf();
        if (tasks.some(t => t.id === Number(taskId) && t.status === "COMPLETED")) setTaskId("");
      }
      else {
        const payload: Record<string, unknown> = { message, studyStatus: rating || null, clearStudyStatus: !rating };
        if (modal === "edit") {
          payload.studyDate = target.id === -1 ? target.studyDate : f.get("studyDate");
          payload.studyMillis = Math.round(Number(f.get("studySeconds")) * 1000);
          const tasks = String(f.get("segments") || "");
          if (tasks) payload.tasks = JSON.parse(tasks);
        }
        result = target.id === -1 ? await api.save({ ...payload, submissionId: newRecordId.current, tasks: payload.tasks ?? [] }) : await api.update(target.id, payload);
      }
      if (!editRecord || session?.id === result.id) receive(result);
      setSelectedDate(result.studyDate);
      setModal(null);
      setNotice(
        modal === "end"
          ? "Session complete. Make room for a little rest."
          : "Session updated.",
      );
    });
  }
  function changeTaskStatus(id: number, status: TaskStatus) {
    void run(async () => {
      const previous = tasks;
      setTasks((current) =>
        current.map((task) =>
          task.id === id
            ? {
                ...task,
                status,
                completedAt:
                  status === "COMPLETED"
                    ? (task.completedAt ?? new Date().toISOString())
                    : null,
              }
            : task,
        ),
      );
      try {
        const saved = await workspace.status(id, status);
        if (status !== "COMPLETED") setHiddenCompletedIds(previous => { const next = new Set(previous); next.delete(id); return next; });
        setTasks((current) =>
          current.map((task) => (task.id === id ? saved : task)),
        );
      } catch (error) {
        setTasks(previous);
        throw error;
      }
    });
  }
  function chooseTask(task: TaskInfo) {
    if (!requireAuth()) return;
    if (live && tab === "focus")
      void run(async () => {
        receive(
          await localTimer.action(session.id, "switch-task", { taskId: task.id }),
        );
        setTaskId(String(task.id));
      });
    else setTaskId(String(task.id));
  }
  async function createTask(name: string) {
    if (!requireAuth()) return;
    await run(async () => {
      const task = await workspace.createTask(name);
      setTasks((previous) => [task, ...previous]);
      setNotice("Task created. Choose it for your next session.");
    });
  }
  function editTask(task: TaskInfo, kind: "edit" | "delete") {
    setError(""); setTaskName(task.name); setTaskDetails(null); setTaskEditor({task, kind});
  }
  function showTaskDetails(id: number) {
    if (requireAuth())
      void run(async () => setTaskDetails(await workspace.task(id)));
  }
  function selectRecord(record: Session, kind: "edit" | "delete") {
    setEditRecord(record);
    setMessage(record.message ?? "");
    setRating(record.studyStatus ?? "");
    setModal(kind);
  }
  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" onClick={() => setTab("focus")}>
          <span className="brand-icon">
            <Leaf size={23} />
          </span>
          xiao an<span className="brand-dot">.</span>
        </a>
        <div className="workspace-label">YOUR PERSONAL SPACE</div>
        <nav aria-label="Main navigation">
          {[
            { id: "focus", icon: Timer, label: "Study Place" },
            { id: "records", icon: BookOpen, label: "Session records" },
            { id: "tasks", icon: ListTodo, label: "Task records" },
            { id: "contact", icon: Mail, label: "Get in touch" },
          ].map(({ id, icon: Icon, label }) => (
            <button
              key={id}
              className={`nav-item ${tab === id ? "active" : ""}`}
              onClick={() => {
                setTab(id);
                setError("");
              }}
            >
              <Icon size={19} />
              {label}
              {tab === id && <span className="nav-dot" />}
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <button
            className="profile"
            onClick={() => (auth ? signout() : setAuthMode("login"))}
          >
            <span className="avatar">
              {auth?.user.name.slice(0, 1).toUpperCase() || "Y"}
            </span>
            <span>
              <strong>{auth?.user.name || "Your study space"}</strong>
              <small>{auth ? "Sign out" : "Sign in to sync"}</small>
            </span>
            {auth ? <LogOut size={17} /> : <ChevronRight size={17} />}
          </button>
        </div>
      </aside>
      <main>
        <header className="topbar">
          <div className="breadcrumb">
            My workspace <ChevronRight size={13} />
            <span>
              {tab === "focus"
                ? "Study Place"
                : tab === "records"
                  ? "Session records"
                  : tab === "tasks"
                    ? "Task records"
                    : "Get in touch"}
            </span>
          </div>
          <div className="header-right">
            <span className="today">
              {new Date(now).toLocaleDateString([], {
                weekday: "short",
                month: "short",
                day: "numeric",
              })}
            </span>
            <span className="header-divider" />
            <button
              className="icon-button"
              aria-label="Help"
              onClick={() => setTab("contact")}
            >
              <CircleHelp size={19} />
            </button>
          </div>
        </header>
        <div className="page-content">
          {tab !== "focus" && <div className="page-heading">
            <div>
              <div className="eyebrow">
                {tab === "focus"
                  ? "MAKE SPACE FOR WHAT MATTERS"
                  : "YOUR STUDY SPACE"}
              </div>
              <h1>
                {tab === "focus"
                  ? "Find your flow."
                  : tab === "records"
                    ? "Every session matters."
                    : tab === "tasks"
                      ? "Make room for progress."
                      : "Let’s stay connected."}
              </h1>
              <p>
                {tab === "focus"
                  ? "One thing at a time. A calmer way to make progress."
                  : tab === "records"
                    ? "Your study days, sessions, and every small step along the way."
                    : tab === "tasks"
                      ? "From a first step to a finished task. Your work, in one place."
                      : "A question, an idea, or a little feedback. We’re listening."}
              </p>
            </div>
            <span className="heading-art">
              <Focus size={42} strokeWidth={1} />
            </span>
          </div>}
          {error && (
            <div className="alert error" role="alert">
              {error}
              <button onClick={() => setError("")} aria-label="Dismiss error">
                <X size={16} />
              </button>
            </div>
          )}
          {notice && (
            <div className="alert success" role="status">
              <Check size={17} />
              {notice}
              <button
                onClick={() => setNotice("")}
                aria-label="Dismiss notification"
              >
                <X size={16} />
              </button>
            </div>
          )}
          {tab === "focus" && (
            <div className="focus-grid study-layout">
              <section className="timer-card study-session-card" aria-label="Start a session">
                <div className="session-setup">
                    <span className="eyebrow">MAKE YOUR NEXT MOVE</span>
                    <h2>Start a session</h2>
                    <p className="muted">Choose how you want to study.</p>
                    <button
                      className="study-type selected"
                      aria-pressed="true"
                    >
                      <span className="soft-icon">
                        <Timer size={22} />
                      </span>
                      <span>
                        <strong>Study by timer</strong>
                        <small>Open-ended focus, at your own pace.</small>
                      </span>
                      <ChevronRight size={18} />
                    </button>
                    <TaskDropZone
                      task={tasks.find(
                        (t) =>
                          t.id === (live ? session.taskId : Number(taskId)),
                      )}
                      tasks={tasks}
                      active={!!live}
                      disabled={busy || loading}
                      onSelect={chooseTask}
                      onClear={() => { setTaskId(""); if (live) void run(async () => receive(await localTimer.action(0, "switch-task", { taskId: null }))); }}
                    />
                </div>
                <div className="session-timer">
                    <div
                      className={`timer-ring ${live && session.lifecycle === "RUNNING" ? "running" : ""}`}
                    >
                      <div className="ring-inner">
                        <span className="timer-caption">
                          {session?.lifecycle === "ENDED"
                            ? "FOCUSED TIME"
                            : "TIME IN FOCUS"}
                        </span>
                        <div
                          onClick={() => { if (live && !busy && !loading) { const seconds = String(Math.floor(times.study / 1e9)); localTimer.freeze(); setDurationEdit({ hours: String(Math.floor(Number(seconds) / 3600)).padStart(2, "0"), minutes: String(Math.floor(Number(seconds) / 60) % 60).padStart(2, "0"), seconds: String(Number(seconds) % 60).padStart(2, "0"), resume: session.lifecycle === "RUNNING" }); } }}
                          className="timer-digits"
                          tabIndex={live ? 0 : -1}
                          onKeyDown={e => { if (live && (e.key === "Enter" || e.key === " ")) { e.preventDefault(); e.currentTarget.click(); } }}
                          role="timer"
                          aria-label="Focused time"
                        >
                          {formatDuration(times.study)}
                        </div>
                        <div className="timer-state">
                          <span className={`status-dot ${live ? "on" : ""}`} />
                          {session?.lifecycle === "RUNNING"
                            ? "You’re doing great"
                            : session?.lifecycle === "PAUSED"
                              ? "Paused. Take your time."
                              : session?.lifecycle === "ENDED"
                                ? "Session complete"
                                : "No rush. Just begin."}
                        </div>
                      </div>
                    </div>
                    {live && <div className="timer-controls"><Button disabled={busy || loading} onClick={() => void run(async () => localTimer.adjust(-60000))}>−1 minute</Button><span>Click time to edit</span><Button disabled={busy || loading} onClick={() => void run(async () => localTimer.adjust(60000))}>+1 minute</Button></div>}
                    {localTimer.storageError && <p role="alert" className="alert error">{localTimer.storageError}</p>}
                    {loading && <p role="status">Timer is controlled by another tab. Close it to continue here.</p>}
                    <div className="timer-controls">
                      {live ? (
                        <>
                          <Button
                            className="primary"
                            disabled={busy || loading}
                            onClick={() =>
                              void run(async () =>
                                receive(
                                  await localTimer.action(
                                    session.id,
                                    session.lifecycle === "PAUSED"
                                      ? "resume"
                                      : "pause",
                                  ),
                                ),
                              )
                            }
                          >
                            {session.lifecycle === "PAUSED" ? (
                              <Play size={17} />
                            ) : (
                              <Pause size={17} />
                            )}{" "}
                            {session.lifecycle === "PAUSED"
                              ? "Resume focus"
                              : "Pause focus"}
                          </Button>
                          <Button
                            disabled={busy || loading}
                            onClick={() => open("end")}
                          >
                            <Square size={15} />
                            Finish session
                          </Button>
                        </>
                      ) : (
                        <Button
                          className="primary start-button"
                          disabled={busy || loading}
                          onClick={() => {
                            if (requireAuth())
                              void run(async () => {
                                receive(await localTimer.start(taskId ? positiveId(taskId) : undefined));
                                refreshTaskShelf();
                              });
                          }}
                        >
                          {busy ? (
                            <LoaderCircle className="spin" size={18} />
                          ) : (
                            <Play size={18} />
                          )}
                          Start focusing
                          <ArrowRight size={17} />
                        </Button>
                      )}
                    </div>
                    <div className="timer-footer">
                      <span>
                        <Clock3 size={15} />
                        {live
                          ? `Study date: ${session.studyDate}`
                          : "Your own pace. Your own progress."}
                      </span>
                    </div>
                </div>
              </section>
              <div className="right-column">
                <TaskShelf
                  tasks={focusTasks(tasks, hiddenCompletedIds)}
                  onStatus={changeTaskStatus}
                  selectedId={
                    live
                      ? (session.taskId ?? undefined)
                      : Number(taskId) || undefined
                  }
                  onSelect={chooseTask}
                  onDetails={(t) => showTaskDetails(t.id)}
                  onCreate={createTask}
                  busy={busy || loading}
                  signedIn={!!auth}
                />
              </div>
            </div>
          )}
          {workspaceError && (
            <div className="alert error" role="alert">
              {workspaceError}
              <button onClick={() => setRevision((v) => v + 1)}>Retry</button>
            </div>
          )}
          {tab === "records" && (
            <div className="records-layout">
              <div className="records-sidebar">
              {recordDateChosen && <Button disabled={busy || !auth} onClick={() => { newRecordId.current=crypto.randomUUID(); setEditRecord({id:-1,lifecycle:"ENDED",studyDate:selectedDate,studyNanos:0,pauseNanos:0,startingTime:"",finishingTime:null,pausedAt:null,taskId:null,sessionTasks:[],message:null,studyStatus:null});setMessage("");setRating("");setModal("edit"); }}>Add study record</Button>}
              <StudyCalendar
                key={selectedDate.slice(0, 7)}
                data={calendar}
                selected={selectedDate}
                onSelect={(date) => { setSelectedDate(date); setRecordDateChosen(true); }}
                loading={workspaceLoading}
              />
              </div>
              <DaySessions
                date={selectedDate}
                sessions={daySessions}
                tasks={tasks}
                loading={workspaceLoading}
                onTask={showTaskDetails}
                onEdit={(s) => selectRecord(s, "edit")}
                onDelete={(s) => selectRecord(s, "delete")}
              />
            </div>
          )}
          {tab === "tasks" && (
            <>
              <TaskRecords
                tasks={tasks}
                onDetails={(t) => showTaskDetails(t.id)}
                onEdit={t => editTask(t, "edit")}
                onDelete={t => editTask(t, "delete")}
                onStatus={changeTaskStatus}
                busy={busy}
              />
              <section className="panel task-create-wide">
                <h3>Add a task</h3>
                <form
                  onSubmit={(e) => {
                    e.preventDefault();
                    const form = e.currentTarget;
                    const name = String(
                      new FormData(form).get("name") || "",
                    ).trim();
                    if (name) void createTask(name).then(() => form.reset());
                  }}
                >
                  <label className="sr-only" htmlFor="task-record-name">
                    Task name
                  </label>
                  <input
                    id="task-record-name"
                    name="name"
                    required
                    maxLength={255}
                    placeholder="What will you work on next?"
                  />
                  <Button className="primary" disabled={busy}>
                    Create task
                  </Button>
                </form>
              </section>
            </>
          )}
          {tab === "contact" && (
            <section className="panel contact-panel">
              <div className="section-title">
                <Mail size={22} />
                <h2>A note to Xiao An</h2>
              </div>
              <form
                onSubmit={(e) => {
                  e.preventDefault();
                  if (contactType && !requireAuth()) return;
                  const f = new FormData(e.currentTarget);
                  const form = e.currentTarget;
                  void run(async () => {
                    await api.contact(contactType, Object.fromEntries(f));
                    form.reset();
                    setNotice(
                      "Your message has been sent. Thank you for reaching out.",
                    );
                  });
                }}
              >
                <div className="segmented">
                  <button
                    type="button"
                    className={!contactType ? "selected" : ""}
                    onClick={() => setContactType(false)}
                  >
                    General feedback
                  </button>
                  <button
                    type="button"
                    className={contactType ? "selected" : ""}
                    onClick={() => setContactType(true)}
                  >
                    Internal contact
                  </button>
                </div>
                <div className="form-grid">
                  <label>
                    Your name
                    <input
                      name="name"
                      required
                      minLength={5}
                      maxLength={30}
                      placeholder="Your full name"
                    />
                  </label>
                  <label>
                    Email
                    <input
                      name="email"
                      type="email"
                      required
                      maxLength={255}
                      placeholder="you@example.com"
                    />
                  </label>
                </div>
                {contactType && (
                  <label>
                    Position
                    <input name="position" required maxLength={100} />
                  </label>
                )}
                <label>
                  Subject
                  <input
                    name="subject"
                    required
                    minLength={5}
                    maxLength={150}
                    placeholder="What’s on your mind?"
                  />
                </label>
                <label>
                  Message
                  <textarea
                    name="message"
                    required
                    minLength={5}
                    maxLength={500}
                    rows={5}
                    placeholder="We’d love to hear from you."
                  />
                </label>
                <Button className="primary" disabled={busy}>
                  {busy ? "Sending…" : "Send message"}
                  <ArrowRight size={16} />
                </Button>
              </form>
            </section>
          )}
          <footer className="page-footer">
            <span>
              <Leaf size={13} /> A little more present, every day.
            </span>
            <span>Made for your peace of mind.</span>
          </footer>
        </div>
      </main>
      {authMode && (
        <Modal
          title={
            authMode === "login"
              ? "Welcome to your space."
              : "Make room for progress."
          }
          close={() => !busy && setAuthMode(null)}
        >
          <p className="muted">
            {authMode === "login"
              ? "Sign in to keep your study time in sync."
              : "Create your Xiao An account."}
          </p>
          {error && (
            <div className="alert error" role="alert">
              {error}
            </div>
          )}
          <form onSubmit={submitAuth}>
            {authMode === "register" && (
              <label>
                Name
                <input
                  name="name"
                  required
                  maxLength={255}
                  autoComplete="name"
                />
              </label>
            )}
            <label>
              Email
              <input
                name="email"
                type="email"
                required
                maxLength={255}
                autoComplete="username"
              />
            </label>
            <label>
              Password
              <input
                name="password"
                type="password"
                required
                minLength={authMode === "register" ? 8 : 1}
                maxLength={72}
                autoComplete={
                  authMode === "register" ? "new-password" : "current-password"
                }
              />
            </label>
            {authMode === "register" && (
              <label>
                Mobile number <small>(optional)</small>
                <input
                  name="mobileNumber"
                  type="tel"
                  maxLength={30}
                  autoComplete="tel"
                />
              </label>
            )}
            {authMode === "login" && import.meta.env.DEV &&
              import.meta.env.VITE_LOCAL_ACCOUNT_EMAIL &&
              import.meta.env.VITE_LOCAL_ACCOUNT_PASSWORD && (
                <Button
                  type="button"
                  disabled={busy}
                  onClick={(e) => {
                    const form = e.currentTarget.form;
                    const email = form?.elements.namedItem("email") as HTMLInputElement | null;
                    const password = form?.elements.namedItem("password") as HTMLInputElement | null;
                    if (email && password) {
                      email.value = import.meta.env.VITE_LOCAL_ACCOUNT_EMAIL;
                      password.value = import.meta.env.VITE_LOCAL_ACCOUNT_PASSWORD;
                      setError("");
                    }
                  }}
                >
                  myaccount
                </Button>
              )}
            <Button className="primary full" disabled={busy}>
              {busy
                ? "Please wait…"
                : authMode === "login"
                  ? "Sign in"
                  : "Create account"}
              <ArrowRight size={17} />
            </Button>
          </form>
          <button
            className="auth-switch"
            disabled={busy}
            onClick={() => {
              setError("");
              setAuthMode(authMode === "login" ? "register" : "login");
            }}
          >
            {authMode === "login"
              ? "New here? Create an account"
              : "Already have an account? Sign in"}
          </button>
          <small className="muted">
            Your sign-in stays in this tab until it expires. You can refresh without signing in again.
          </small>
        </Modal>
      )}
      {taskDetails && (
        <Modal title={taskDetails.task.name} close={() => setTaskDetails(null)}>
          <TaskHistory
            details={taskDetails}
            busy={busy}
            onEdit={() => editTask(taskDetails.task, "edit")}
            onDelete={() => editTask(taskDetails.task, "delete")}
            onSession={(record) => {
              setTaskDetails(null); setSelectedDate(record.studyDate); setJumpSession(record.id); setTab("records");
            }}
          />
        </Modal>
      )}
      {taskEditor && <Modal title={taskEditor.kind === "edit" ? "Edit task" : "Delete task?"} close={() => { if (!busy) setTaskEditor(null); }}>
        <form onSubmit={e => { e.preventDefault(); void run(async () => {
          const id = taskEditor.task.id;
          if (taskEditor.kind === "edit") {
            const updated = await workspace.renameTask(id, taskName.trim());
            setTasks(current => current.map(t => t.id === id ? updated : t));
          } else {
            await workspace.deleteTask(id);
            // A local draft is independent of the saved session records.
            const draft = localTimer.current();
            if (draft && draft.lifecycle !== "ENDED") receive({...draft, taskId: draft.taskId === id ? null : draft.taskId, sessionTasks: draft.sessionTasks.filter(t => t.taskId !== id)});
            if (Number(taskId) === id) setTaskId("");
            setTasks(current => current.filter(t => t.id !== id));
          }
          setTaskEditor(null); setNotice(taskEditor.kind === "edit" ? "Task updated." : "Task deleted. Session durations preserved.");
        }); }}>
          {error && <p role="alert" className="alert error">{error}</p>}
          {taskEditor.kind === "edit" ? <label>Task name<input required maxLength={255} value={taskName} onChange={e => setTaskName(e.target.value)}/></label> : <p>Delete “{taskEditor.task.name}”? Sessions and their total study time will be kept. This task’s links will be removed.</p>}
          <Button className="primary" disabled={busy || (taskEditor.kind === "edit" && !taskName.trim())}>{busy ? "Saving…" : taskEditor.kind === "edit" ? "Save task" : "Delete task"}</Button>
        </form>
      </Modal>}
      {durationEdit && <Modal title="Edit study duration" close={() => { if (durationEdit.resume) void run(async () => receive(await localTimer.action(0, "resume"))); setDurationEdit(null); }}>
        <form onSubmit={e => { e.preventDefault(); void run(async () => { localTimer.adjust((Number(durationEdit.hours) * 3600 + Number(durationEdit.minutes) * 60 + Number(durationEdit.seconds)) * 1000, true); if (durationEdit.resume) receive(await localTimer.action(0, "resume")); setDurationEdit(null); }); }}>
          {error && <p role="alert">{error}</p>}
          <div className="duration-fields">{(["hours", "minutes", "seconds"] as const).map(unit => <label key={unit}>{unit[0].toUpperCase() + unit.slice(1)}<input type="number" min="0" max={unit === "hours" ? 2501 : 59} step="1" required value={durationEdit[unit]} onChange={e => setDurationEdit({...durationEdit, [unit]:e.target.value})}/></label>)}</div>
          <Button className="primary">Save duration</Button>
        </form>
      </Modal>}
      {modal && modalSession && (
        <Modal
          title={
            modal === "end"
              ? "A moment to reflect."
              : modal === "edit"
                ? "Edit your session"
                : modal === "task"
                  ? "Change your focus"
                  : "Delete this session?"
          }
          close={() => !busy && setModal(null)}
        >
          {error && (
            <div className="alert error" role="alert">
              {error}
            </div>
          )}
          {(modal === "edit" || modal === "end") && (
            <form onSubmit={submitEdit}>
              <label>
                How did it feel?
                <select
                  value={rating}
                  onChange={(e) => setRating(e.target.value as Rating | "")}
                >
                  <option value="">No rating</option>
                  <option value="GOOD">Good — in the flow</option>
                  <option value="MEDIUM">Okay — showing up counts</option>
                  <option value="BAD">
                    Difficult — tomorrow is another day
                  </option>
                </select>
              </label>
              <label>
                Reflection
                <textarea
                  aria-label="Reflection"
                  value={message}
                  maxLength={4000}
                  rows={3}
                  onChange={(e) => setMessage(e.target.value)}
                  placeholder="What would you like to remember?"
                />
              </label>
              {modal === "edit" && (
                <div className="session-edit-timing">
                  {modalSession.id === -1 ? <p>Study date: <strong>{modalSession.studyDate}</strong></p> : <label>Study date<input name="studyDate" type="date" required defaultValue={modalSession.studyDate} /></label>}
                  <SegmentEditor key={modalSession.id} session={modalSession} tasks={tasks} />
                </div>
              )}
              <Button className="primary full" disabled={busy}>
                {busy
                  ? "Saving…"
                  : modal === "end"
                    ? "Finish & save reflection"
                    : "Save changes"}
                <Check size={17} />
              </Button>
            </form>
          )}
          {modal === "task" && (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                const f = new FormData(e.currentTarget);
                void run(async () => {
                  receive(
                    await localTimer.action(modalSession.id, "switch-task", {
                      taskId: positiveId(String(f.get("taskId"))),
                    }),
                  );
                  setModal(null);
                  setNotice("Your new focus is ready.");
                });
              }}
            >
              <p className="muted">
                Choose a task. Your session keeps its current running or paused
                state.
              </p>
              <label>
                Task
                <select
                  name="taskId"
                  required
                  defaultValue={modalSession.taskId ?? ""}
                >
                  <option value="" disabled>
                    Choose a task
                  </option>
                  {tasks.map((t) => (
                    <option key={t.id} value={t.id}>
                      {t.name}
                    </option>
                  ))}
                </select>
              </label>
              <Button className="primary full" disabled={busy}>
                Switch task
                <ArrowRight size={16} />
              </Button>
            </form>
          )}
          {modal === "delete" && (
            <>
              <p className="muted">
                Session #{modalSession.id} and its task durations will be
                permanently removed. Linked tasks will remain.
              </p>
              <div className="actions">
                <Button disabled={busy} onClick={() => setModal(null)}>
                  Keep session
                </Button>
                <Button
                  className="danger"
                  disabled={busy}
                  onClick={() =>
                    void run(async () => {
                      await api.delete(modalSession.id);
                      if (session?.id === modalSession.id) receive(null);
                      setModal(null);
                      setNotice("Session deleted.");
                    })
                  }
                >
                  Delete session
                </Button>
              </div>
            </>
          )}
        </Modal>
      )}
    </div>
  );
}
export default App;
