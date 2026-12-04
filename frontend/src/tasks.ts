import type { TaskInfo } from "./services/workspace";
import { dateKey } from "./time";

// The backend returns completion timestamps as UTC LocalDateTime values.
export function completionDate(task: TaskInfo) {
  if (!task.completedAt) return null;
  const instant = new Date(
    /(?:Z|[+-]\d\d:\d\d)$/.test(task.completedAt)
      ? task.completedAt
      : `${task.completedAt}Z`,
  );
  return Number.isNaN(instant.getTime()) ? null : dateKey(instant);
}
// Completed tasks stay visible until the next explicit session boundary refresh.
export function focusTasks(tasks: TaskInfo[], hiddenCompletedIds: ReadonlySet<number>) {
  return tasks.filter(task => task.status !== "COMPLETED" || !hiddenCompletedIds.has(task.id));
}
export function completedGroups(tasks: TaskInfo[]) {
  const groups = new Map<string, TaskInfo[]>();
  for (const task of tasks
    .filter((t) => t.status === "COMPLETED")
    .sort((a, b) => (b.completedAt ?? "").localeCompare(a.completedAt ?? ""))) {
    const key = completionDate(task) ?? "Unknown completion date";
    groups.set(key, [...(groups.get(key) ?? []), task]);
  }
  return [...groups.entries()].sort(([a], [b]) => b.localeCompare(a));
}
