import { describe, expect, it } from "vitest";
import { adjust, payload, snapshot } from "./localTimer";
import type { Draft } from "./localTimer";
const draft = (): Draft => ({ id: 0, draftId: "a", lifecycle: "RUNNING", studyDate: "2026-11-30", startingTime: "", finishingTime: null, pausedAt: null, studyNanos: 10e9, pauseNanos: 0, taskId: 1, message: null, studyStatus: null, sessionTasks: [{id:1,taskId:1,studyNanos:5e9,pauseNanos:0,startingTime:"",finishingTime:null},{id:2,taskId:2,studyNanos:3e9,pauseNanos:0,startingTime:"",finishingTime:null}] });
describe("local draft accounting", () => {
 it("counts elapsed time only for the active task and retains the start date", () => {
  const s=snapshot(draft(),1000,4000); expect(s.studyNanos).toBe(13e9); expect(s.sessionTasks.map(t=>t.studyNanos)).toEqual([8e9,3e9]); expect(s.studyDate).toBe("2026-11-30");
  expect(snapshot({...s,lifecycle:"PAUSED"},4000,90000).studyNanos).toBe(13e9);
 });
 it("reduces the active task first and keeps other task totals nonnegative", () => {
  expect(adjust(draft(),-4000).sessionTasks[0].studyNanos).toBe(1e9);
  expect(adjust(draft(),-6000).sessionTasks.map(t=>t.studyNanos)).toEqual([0,2e9]);
  expect(adjust({...draft(),taskId:null},-6000).studyNanos).toBe(4e9);
 });
 it("clamps a subtraction below one minute to zero, including every task", () => {
  const result = adjust(draft(), -60000);
  expect(result.studyNanos).toBe(0);
  expect(result.sessionTasks.map(t => t.studyNanos)).toEqual([0, 0]);
  expect(adjust(result, -60000).studyNanos).toBe(0);
 });
 it("submits integer milliseconds without switch timestamps or pause accounting", () => {
  expect(payload(draft())).toMatchObject({submissionId:"a",studyDate:"2026-11-30",studyMillis:10000,tasks:[{taskId:1,studyMillis:5000},{taskId:2,studyMillis:3000}]});
  expect(payload(draft())).not.toHaveProperty("startingTime");
 });
});
