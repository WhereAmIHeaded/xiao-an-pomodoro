export type Rating = "GOOD" | "MEDIUM" | "BAD";
export interface User {
  userId: number;
  name: string;
  email: string;
  mobileNumber: string | null;
  role: string;
}
export interface Login {
  message: string;
  user: User;
  jwtToken: string;
}
export interface Segment {
  id: number;
  taskId: number;
  startingTime: string;
  finishingTime: string | null;
  studyNanos: number;
  pauseNanos: number;
}
export interface Session {
  id: number;
  lifecycle: "RUNNING" | "PAUSED" | "ENDED";
  studyDate: string;
  startingTime: string;
  finishingTime: string | null;
  pausedAt: string | null;
  studyNanos: number;
  pauseNanos: number;
  message: string | null;
  studyStatus: Rating | null;
  taskId: number | null;
  sessionTasks: Segment[];
}
export class ApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}
let token: string | null = null;
export function setToken(value: string | null) {
  token = value;
}
const base = "/api/1.0";
async function csrf(): Promise<{ headerName: string; token: string }> {
  const r = await fetch(`${base}/csrf-token/public`, {
    credentials: "include",
    signal: AbortSignal.timeout(20000),
  });
  if (!r.ok)
    throw new ApiError(
      r.status,
      "Could not establish a secure connection. Check that the backend is running.",
    );
  return r.json();
}
export async function request<T>(
  path: string,
  method = "GET",
  body?: unknown,
  publicRoute = false,
): Promise<T> {
  const headers: Record<string, string> = { Accept: "application/json" };
  if (body !== undefined) headers["Content-Type"] = "application/json";
  if (token && !publicRoute) headers.Authorization = `Bearer ${token}`;
  try {
    if (method !== "GET") {
      const c = await csrf();
      headers[c.headerName] = c.token;
    }
    const r = await fetch(base + path, {
      method,
      headers,
      credentials: "include",
      signal: AbortSignal.timeout(20000),
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    const raw = await r.text();
    let data: unknown = raw;
    try {
      data = raw ? JSON.parse(raw) : null;
    } catch {
      /* Contact endpoints return text. */
    }
    if (!r.ok) {
      if (r.status === 401 && !publicRoute)
        window.dispatchEvent(new Event("auth-expired"));
      const obj =
        data && typeof data === "object"
          ? (data as Record<string, unknown>)
          : null;
      const message = obj
        ? String(
            obj.message ||
              obj.errorMessage ||
              Object.entries(obj)
                .map(([k, v]) => `${k}: ${v}`)
                .join(" · "),
          )
        : raw;
      throw new ApiError(
        r.status,
        message ||
          ({
            401: "Please sign in again.",
            403: "Security validation failed. Please try again.",
            404: "This record is unavailable.",
            409: "The session changed. Refresh and try again.",
          }[r.status] ??
            `Request failed (${r.status})`),
      );
    }
    return data as T;
  } catch (e) {
    if (e instanceof ApiError) throw e;
    throw new Error(
      "Cannot reach Xiao An. Check your connection and the backend on port 8081.",
    );
  }
}
export const api = {
  login: (username: string, password: string) =>
    request<Login>("/auth/login/public", "POST", { username, password }, true),
  register: (body: unknown) =>
    request("/auth/register/public", "POST", body, true),
  save: (body: unknown) => request<Session>("/study/sessions", "POST", body),
  submission: (id: string) => request<Session>(`/study/sessions/submissions/${id}`),
  get: (id: number) => request<Session>(`/study/sessions/${id}`),
  metadata: (id: number, body: unknown) =>
    request<Session>(`/study/sessions/${id}/metadata`, "PUT", body),
  update: (id: number, body: unknown) =>
    request<Session>(`/study/sessions/${id}`, "PATCH", body),
  delete: (id: number) => request<void>(`/study/sessions/${id}`, "DELETE"),
  contact: (internal: boolean, body: unknown) =>
    request<string>(
      `/contacts/${internal ? "internal" : "public"}`,
      "POST",
      body,
      !internal,
    ),
};
