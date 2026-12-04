import { describe, expect, it } from "vitest";
import { completedGroups, focusTasks } from "./tasks";
import type { TaskInfo } from "./services/workspace";
const task = (
  id: number,
  completedAt: string | null,
  status: TaskInfo["status"] = "COMPLETED",
): TaskInfo => ({ id, name: `Task ${id}`, completedAt, status });
describe("focus task session refresh", () => {
  it("keeps newly completed tasks until a session boundary hides them", () => {
    const tasks = [task(1, "2026-11-12T15:00:00"), task(2, null, "NEW")];
    expect(focusTasks(tasks, new Set()).map(t => t.id)).toEqual([1,2]);
    expect(focusTasks(tasks, new Set([1])).map(t => t.id)).toEqual([2]);
    expect(tasks).toHaveLength(2);
  });
  it("retains unfinished tasks even if they were previously completed", () => {
    expect(focusTasks([task(1,null,"IN_PROGRESS"),task(2,null,"NEW")],new Set([1,2]))).toHaveLength(2);
  });
});
describe("completed task dates", () => {
  it("groups by local completion date, newest first, retaining every task", () => {
    const groups = completedGroups([
      task(1, "2026-11-12T15:00:00"),
      task(2, "2026-11-13T15:00:00"),
      task(3, "2026-11-13T16:00:00"),
      task(4, null, "NEW"),
    ]);
    expect(groups.map(([date]) => date)).toEqual(["2026-11-13", "2026-11-12"]);
    expect(groups[0][1].map((t) => t.id)).toEqual([3, 2]);
  });
});
