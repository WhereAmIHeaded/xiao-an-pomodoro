import type { Session } from "./services/api";
export function formatDuration(nanos: number) {
  const seconds = Math.max(0, Math.floor(nanos / 1e9));
  return [
    Math.floor(seconds / 3600),
    Math.floor(seconds / 60) % 60,
    seconds % 60,
  ]
    .map((v) => String(v).padStart(2, "0"))
    .join(":");
}
export function elapsed(
  session: Session | null,
  received: number,
  now: number,
) {
  const delta = Math.max(0, now - received) * 1e6;
  return {
    study:
      (session?.studyNanos ?? 0) +
      (session?.lifecycle === "RUNNING" ? delta : 0),
    pause: 0,
  };
}
export function localInput(iso: string | null) {
  if (!iso) return "";
  const d = new Date(iso);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 19);
}

export function dateKey(date: Date) {
  return `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, "0")}-${String(date.getDate()).padStart(2, "0")}`;
}

// datetime-local can omit :00 seconds; compare at the editor's displayed precision.
export function changedLocalTime(input: string, original: string | null) {
  return (
    Boolean(input) &&
    (!original ||
      new Date(input).getTime() !== new Date(localInput(original)).getTime())
  );
}
