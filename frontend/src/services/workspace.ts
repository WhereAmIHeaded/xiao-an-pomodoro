import { request } from "./api";
import type { Session } from "./api";
export type TaskStatus = "NEW" | "IN_PROGRESS" | "COMPLETED";
export interface TaskInfo {
  id: number;
  name: string;
  status: TaskStatus;
  completedAt: string | null;
  studyNanos?: number;
}
export interface DayInfo {
  date: string;
  sessionCount: number;
  studyNanos: number;
}
export interface CalendarInfo {
  days: DayInfo[];
  currentStreak: number;
  longestStreak: number;
}
export interface TaskDetails {
  task: TaskInfo;
  sessionCount: number;
  segmentCount: number;
  studyDayCount: number;
  studyNanos: number;
  pauseNanos: number;
  firstStudiedAt: string | null;
  lastStudiedAt: string | null;
  days: {
    date: string;
    sessionCount: number;
    segmentCount: number;
    studyNanos: number;
    pauseNanos: number;
  }[];
  sessions: Session[];
}
export const workspace = {
  tasks: () => request<TaskInfo[]>("/study/tasks"),
  createTask: (name: string) =>
    request<TaskInfo>("/study/tasks", "POST", { name }),
  status: (id: number, status: TaskStatus) =>
    request<TaskInfo>(`/study/tasks/${id}/status`, "PATCH", { status }),
  renameTask: (id: number, name: string) => request<TaskInfo>(`/study/tasks/${id}`, "PATCH", { name }),
  deleteTask: (id: number) => request<void>(`/study/tasks/${id}`, "DELETE"),
  task: (id: number) => request<TaskDetails>(`/study/tasks/${id}`),
  calendar: () =>
    request<CalendarInfo>(
      `/study/calendar?timezone=${encodeURIComponent(Intl.DateTimeFormat().resolvedOptions().timeZone)}`,
    ),
  day: (date: string) => request<Session[]>(`/study/days/${date}/sessions`),
};
