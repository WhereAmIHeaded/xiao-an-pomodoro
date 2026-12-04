import { describe, expect, it } from "vitest";
import { changedLocalTime, elapsed, formatDuration } from "./time";
import type { Session } from "./services/api";
const snapshot = { studyNanos: 5e9, pauseNanos: 2e9 } as Session;
describe("local duration timer", () => {
  it("advances study only while running", () => {
    expect(elapsed({ ...snapshot, lifecycle: "RUNNING" }, 1000, 4000)).toEqual({
      study: 8e9,
      pause: 0,
    });
  });
  it("advances pauses without counting them as study", () => {
    expect(elapsed({ ...snapshot, lifecycle: "PAUSED" }, 1000, 4000)).toEqual({
      study: 5e9,
      pause: 0,
    });
  });
  it("freezes ended sessions and guards backward device time", () => {
    expect(elapsed({ ...snapshot, lifecycle: "ENDED" }, 1000, 4000).study).toBe(
      5e9,
    );
    expect(
      elapsed({ ...snapshot, lifecycle: "RUNNING" }, 4000, 1000).study,
    ).toBe(5e9);
  });
  it("formats nanos including hours above 24", () => {
    expect(formatDuration(90061000000000)).toBe("25:01:01");
    expect(formatDuration(0)).toBe("00:00:00");
  });
});

describe("timestamp editor precision", () => {
  it("preserves subsecond server time when the browser removes zero seconds", () => {
    const original = "2026-11-14T00:59:00.446335Z";
    const local = new Date(original);
    const normalized = `${local.getFullYear()}-${String(local.getMonth() + 1).padStart(2, "0")}-${String(local.getDate()).padStart(2, "0")}T${String(local.getHours()).padStart(2, "0")}:${String(local.getMinutes()).padStart(2, "0")}`;
    expect(changedLocalTime(normalized, original)).toBe(false);
    expect(changedLocalTime(normalized + ":01", original)).toBe(true);
  });
});
