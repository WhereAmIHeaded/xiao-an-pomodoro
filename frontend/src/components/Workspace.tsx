import { useEffect, useRef, useState } from "react";
import {
  ChevronLeft,
  ChevronRight,
  Flame,
  GripVertical,
  Plus,
  Timer,
  X,
  ArrowRight,
  Check,
  CalendarDays,
} from "lucide-react";
import type {
  CalendarInfo,
  TaskInfo,
  TaskDetails,
  TaskStatus,
} from "../services/workspace";
import type { Session } from "../services/api";
import { formatDuration, dateKey } from "../time";
import { completedGroups } from "../tasks";

const statusLabels: Record<TaskStatus, string> = {
  NEW: "Not started",
  IN_PROGRESS: "In progress",
  COMPLETED: "Completed",
};
export function StudyCalendar({
  data,
  selected,
  onSelect,
  loading,
}: {
  data: CalendarInfo;
  selected: string;
  onSelect: (date: string) => void;
  loading: boolean;
}) {
  const [month, setMonth] = useState(() => new Date(`${selected}T12:00:00`));
  const first = new Date(month.getFullYear(), month.getMonth(), 1);
  const days = new Date(month.getFullYear(), month.getMonth() + 1, 0).getDate();
  const marked = new Map(data.days.map((d) => [d.date, d]));
  const cells = Array.from(
    { length: Math.ceil((first.getDay() + days) / 7) * 7 },
    (_, i) => i - first.getDay() + 1,
  );
  return (
    <section className="panel calendar-panel" aria-label="Study calendar">
      <div className="calendar-heading">
        <div>
          <span className="eyebrow">YOUR CONSISTENCY</span>
          <h2>
            {month.toLocaleDateString([], { month: "long", year: "numeric" })}
          </h2>
        </div>
        <div className="calendar-controls">
          <button
            className="icon-button"
            aria-label="Previous month"
            onClick={() =>
              setMonth(new Date(month.getFullYear(), month.getMonth() - 1, 1))
            }
          >
            <ChevronLeft size={18} />
          </button>
          <button
            className="icon-button"
            aria-label="Next month"
            onClick={() =>
              setMonth(new Date(month.getFullYear(), month.getMonth() + 1, 1))
            }
          >
            <ChevronRight size={18} />
          </button>
        </div>
      </div>
      <div className="calendar-weekdays">
        {["Su", "Mo", "Tu", "We", "Th", "Fr", "Sa"].map((d) => (
          <span key={d}>{d}</span>
        ))}
      </div>
      <div className="calendar-days" aria-busy={loading}>
        {cells.map((d, i) => {
          if (d < 1 || d > days) return <span key={i} />;
          const key = dateKey(
            new Date(month.getFullYear(), month.getMonth(), d),
          );
          const info = marked.get(key);
          const consecutive =
            marked.has(
              dateKey(new Date(month.getFullYear(), month.getMonth(), d - 1)),
            ) ||
            marked.has(
              dateKey(new Date(month.getFullYear(), month.getMonth(), d + 1)),
            );
          return (
            <button
              key={i}
              type="button"
              className={`${info ? "studied" : ""} ${selected === key ? "selected" : ""} ${info && consecutive ? "streak-day" : ""}`}
              onClick={() => onSelect(key)}
              aria-label={`${key}${info ? `, ${info.sessionCount} study sessions` : ", no study sessions"}`}
              aria-pressed={selected === key}
            >
              <span>{d}</span>
              {info && <i />}
            </button>
          );
        })}
      </div>
      <div className="calendar-legend">
        <span>
          <i />
          Day with sessions
        </span>
        <span>
          <Flame size={13} />
          Consecutive study days
        </span>
      </div>
      <div className="streak-summary">
        <div>
          <Flame size={19} />
          <strong>
            {data.currentStreak}
            <small>day streak</small>
          </strong>
        </div>
        <span>
          Longest streak <b>{data.longestStreak} days</b>
        </span>
      </div>
    </section>
  );
}
export function TaskShelf({
  tasks,
  selectedId,
  onSelect,
  onDetails,
  onCreate,
  onStatus,
  busy,
  signedIn,
}: {
  tasks: TaskInfo[];
  selectedId?: number;
  onSelect: (task: TaskInfo) => void;
  onDetails: (task: TaskInfo) => void;
  onCreate: (name: string) => Promise<void>;
  onStatus: (id: number, status: TaskStatus) => void;
  busy: boolean;
  signedIn: boolean;
}) {
  const [name, setName] = useState("");
  const [search, setSearch] = useState("");
  const filtered = tasks.filter((t) =>
    t.name.toLowerCase().includes(search.toLowerCase()),
  );
  return (
    <section className="panel task-shelf">
      <div className="shelf-heading">
        <div>
          <span className="eyebrow">YOUR NEXT SMALL STEP</span>
          <h2>
            Task list <span>{tasks.length}</span>
          </h2>
        </div>
        <GripVertical size={19} />
      </div>
      <p className="muted">
        Drag a task into your session, or choose it below.
      </p>
      <form
        className="new-task-form"
        onSubmit={async (e) => {
          e.preventDefault();
          if (!name.trim()) return;
          await onCreate(name.trim());
          setName("");
        }}
      >
        <label className="sr-only" htmlFor="new-task">
          New task name
        </label>
        <input
          id="new-task"
          value={name}
          onChange={(e) => setName(e.target.value)}
          required
          maxLength={255}
          placeholder="Add a task…"
        />
        <button
          className="button primary"
          disabled={busy}
          aria-label="Create task"
        >
          <Plus size={18} />
        </button>
      </form>
      {tasks.length > 5 && (
        <input
          aria-label="Search tasks"
          placeholder="Find a task…"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      )}
      <div className="shelf-scroll">
        {!tasks.length && (
          <div className="task-empty">
            <CalendarDays size={25} />
            <p>
              {signedIn
                ? "A fresh list. What will you work on?"
                : "Sign in to see your tasks."}
            </p>
          </div>
        )}
        {(["IN_PROGRESS", "NEW", "COMPLETED"] as TaskStatus[]).map((status) => {
          const group = filtered.filter((t) => t.status === status);
          return (
            group.length > 0 && (
              <div className="task-group" key={status}>
                <h3>
                  {statusLabels[status]} <span>{group.length}</span>
                </h3>
                {group.map((task) => (
                  <div
                    key={task.id}
                    className={`task-item ${task.status === "IN_PROGRESS" ? "in-progress" : ""} ${selectedId === task.id ? "chosen" : ""}`}
                    draggable={!busy}
                    onDragStart={(e) => {
                      e.dataTransfer.setData(
                        "application/x-xiaoan-task",
                        String(task.id),
                      );
                      e.dataTransfer.effectAllowed = "copy";
                    }}
                  >
                    <span className="task-drag-handle" title={`Drag ${task.name}`}><GripVertical size={14}/></span>
                    <button
                      className="task-name"
                      onClick={() => onDetails(task)}
                    >
                      <strong>{task.name}</strong>
                    </button>
                    <select
                      className="shelf-status"
                      aria-label={`Status of ${task.name}`}
                      value={task.status}
                      disabled={busy}
                      onChange={(e) =>
                        onStatus(task.id, e.target.value as TaskStatus)
                      }
                    >
                      {Object.entries(statusLabels).map(([value, label]) => (
                        <option key={value} value={value}>
                          {label}
                        </option>
                      ))}
                    </select>
                    <button
                      className="task-choose"
                      disabled={busy}
                      onClick={() => onSelect(task)}
                      aria-label={`Choose ${task.name}`}
                    >
                      {selectedId === task.id ? (
                        <Check size={16} />
                      ) : (
                        <Plus size={16} />
                      )}
                    </button>
                  </div>
                ))}
              </div>
            )
          );
        })}
      </div>
    </section>
  );
}
export function TaskDropZone({
  task,
  active,
  disabled,
  tasks,
  onSelect,
  onClear,
}: {
  task?: TaskInfo;
  active: boolean;
  disabled: boolean;
  tasks: TaskInfo[];
  onSelect: (task: TaskInfo) => void;
  onClear: () => void;
}) {
  const [over, setOver] = useState(false);
  return (
    <div
      className={`task-drop ${over ? "drag-over" : ""} ${task ? "filled" : ""}`}
      onDragOver={(e) => {
        if (!disabled) {
          e.preventDefault();
          setOver(true);
        }
      }}
      onDragLeave={() => setOver(false)}
      onDrop={(e) => {
        e.preventDefault();
        setOver(false);
        if (disabled) return;
        const task = tasks.find(
          (t) =>
            String(t.id) ===
            e.dataTransfer.getData("application/x-xiaoan-task"),
        );
        if (task) onSelect(task);
      }}
    >
      <div>
        <span className="eyebrow">
          {active ? "CURRENT TASK" : "SESSION TASK"}
        </span>
        <strong>{task?.name || "Drop a task here"}</strong>
        <small>
          {task
            ? active
              ? "Drag another task here to switch focus."
              : "Ready for your next session."
            : "Choose from the task list, or start with free focus."}
        </small>
      </div>
      {task && (
        <button
          className="icon-button"
          aria-label="Clear selected task"
          disabled={disabled}
          onClick={onClear}
        >
          <X size={17} />
        </button>
      )}
    </div>
  );
}
export function DaySessions({
  date,
  sessions,
  tasks,
  loading,
  onTask,
  onEdit,
  onDelete,
}: {
  date: string;
  sessions: Session[];
  tasks: TaskInfo[];
  loading: boolean;
  onTask: (id: number) => void;
  onEdit: (s: Session) => void;
  onDelete: (s: Session) => void;
}) {
  return (
    <section className="day-sessions" aria-busy={loading}>
      <div className="day-heading">
        <div>
          <span className="eyebrow">YOUR STUDY DAY</span>
          <h2>
            {new Date(date + "T12:00:00").toLocaleDateString([], {
              weekday: "long",
              month: "long",
              day: "numeric",
            })}
          </h2>
        </div>
        <span className="pill">
          {sessions.length} {sessions.length === 1 ? "session" : "sessions"}
        </span>
      </div>
      {loading ? (
        <div className="panel muted">Loading your sessions…</div>
      ) : !sessions.length ? (
        <div className="panel day-empty">
          <CalendarDays size={29} />
          <h3>A little space for a new beginning.</h3>
          <p>No sessions on this date yet.</p>
        </div>
      ) : (
        sessions.map((s, i) => (
          <article key={s.id} id={`session-${s.id}`} tabIndex={-1} className="panel day-session-card">
            <div className="record-title">
              <div>
                <span className="eyebrow">
                  SESSION {i + 1} · STUDY BY TIMER
                </span>
                <h3>
                  <Timer size={18} />
                  {s.studyDate}
                </h3>
              </div>
              <span className="pill">{s.lifecycle.toLowerCase()}</span>
            </div>
            <div className="session-summary">
              <strong>
                {formatDuration(s.studyNanos)}
                <small>focused</small>
              </strong>

              <span>{s.studyStatus?.toLowerCase() || "Not rated"}</span>
            </div>
            {s.message && <p className="record-note">{s.message}</p>}
            <div className="session-segments">
              {s.sessionTasks.length ? (
                s.sessionTasks.map((segment) => (
                  <button
                    key={segment.id}
                    onClick={() => onTask(segment.taskId)}
                    className="session-segment"
                  >
                    <div>
                      <strong>
                        {tasks.find((t) => t.id === segment.taskId)?.name ||
                          "Task"}
                      </strong>
                      <small>
                        Accumulated task time
                      </small>
                    </div>
                    <span>{formatDuration(segment.studyNanos)}</span>
                    <ArrowRight size={14} />
                  </button>
                ))
              ) : (
                <p className="muted free-focus-label">
                  Free focus · no task linked
                </p>
              )}
            </div>
            <div className="session-card-actions">
              <button className="text-link" onClick={() => onEdit(s)}>
                Edit session
              </button>
              <button
                className="text-link danger-link"
                onClick={() => onDelete(s)}
              >
                Delete session
              </button>
            </div>
          </article>
        ))
      )}
    </section>
  );
}
export function TaskRecords({
  tasks,
  onDetails,
  onStatus,
  onEdit,
  onDelete,
  busy,
}: {
  tasks: TaskInfo[];
  onDetails: (t: TaskInfo) => void;
  onStatus: (id: number, status: TaskStatus) => void;
  onEdit: (t: TaskInfo) => void;
  onDelete: (t: TaskInfo) => void;
  busy: boolean;
}) {
  const [query, setQuery] = useState("");
  const filtered = tasks.filter((t) =>
    t.name.toLowerCase().includes(query.toLowerCase()),
  );
  function card(t: TaskInfo) {
    return (
      <article className="task-record-card" key={t.id}>
        <button onClick={() => onDetails(t)}>
          <h3>{t.name}</h3>
          <strong className="task-card-duration">{formatDuration(t.studyNanos ?? 0)}</strong>
          <span>
            View study history <ArrowRight size={13} />
          </span>
        </button>
        <label>
          <span className="sr-only">Status of {t.name}</span>
          <select
            aria-label={`Status of ${t.name}`}
            value={t.status}
            disabled={busy}
            onChange={(e) => onStatus(t.id, e.target.value as TaskStatus)}
          >
            {Object.entries(statusLabels).map(([value, label]) => (
              <option key={value} value={value}>
                {label}
              </option>
            ))}
          </select>
        </label>
        <div className="task-record-actions"><button className="text-link" disabled={busy} onClick={() => onEdit(t)}>Edit</button><button className="text-link danger-link" disabled={busy} onClick={() => onDelete(t)}>Delete</button></div>
      </article>
    );
  }
  return (
    <>
      <label className="task-search">
        Search tasks
        <input
          placeholder="Find a task by name…"
          value={query}
          onChange={(e) => setQuery(e.target.value)}
        />
      </label>
      <div className="task-board">
        {(["IN_PROGRESS", "NEW", "COMPLETED"] as TaskStatus[]).map((status) => (
          <section key={status} className="task-board-column">
            <h2>
              <span className={`task-status-dot ${status.toLowerCase()}`} />
              {statusLabels[status]}
              <small>
                {filtered.filter((t) => t.status === status).length}
              </small>
            </h2>
            {status === "COMPLETED"
              ? completedGroups(filtered).map(([day, group]) => (
                  <section className="completion-date-group" key={day}>
                    <h3>
                      {day === "Unknown completion date"
                        ? day
                        : new Date(day + "T12:00:00").toLocaleDateString([], {
                            year: "numeric",
                            month: "long",
                            day: "numeric",
                          })}
                      <span>{group.length} tasks</span>
                    </h3>
                    {group.map(card)}
                  </section>
                ))
              : filtered.filter((t) => t.status === status).map(card)}
            {!filtered.some((t) => t.status === status) && (
              <p className="board-empty">No tasks here yet.</p>
            )}
          </section>
        ))}
      </div>
    </>
  );
}
export function TaskHistory({ details, onSession, onEdit, onDelete, busy }: {
  details: TaskDetails;
  onSession: (session: Session) => void;
  onEdit: () => void;
  onDelete: () => void;
  busy: boolean;
}) {
  return <>
    <div className="task-detail-actions"><span className="pill">{statusLabels[details.task.status]}</span><button className="button" disabled={busy} onClick={onEdit}>Edit</button><button className="text-link danger-link" disabled={busy} onClick={onDelete}>Delete</button></div>
    <div className="task-total"><strong>{formatDuration(details.studyNanos)}</strong><span>Total focused time</span></div>
    <div className="task-detail-metrics"><div><strong>{details.studyDayCount}</strong><small>study days</small></div><div><strong>{details.sessionCount}</strong><small>sessions</small></div><div><strong>{details.segmentCount}</strong><small>task totals</small></div></div>
    <h3 className="history-heading">Study history by day</h3>
    {!details.days.length && <p className="muted">No study time yet. Choose this task for your next session.</p>}
    {details.days.map(day => <section key={day.date} className="task-history-day">
      <h4>{new Date(day.date + "T12:00:00").toLocaleDateString([], {year:"numeric", month:"long", day:"numeric"})}<span>{formatDuration(day.studyNanos)}</span></h4>
      {details.sessions.filter(s => s.studyDate === day.date).map(s => <button className="task-day-row" key={s.id} onClick={() => onSession(s)}>
        <div><strong>Session #{s.id}</strong><small>{s.message || "Study by timer"}</small></div>
        <span>{formatDuration(s.sessionTasks.filter(t => t.taskId === details.task.id).reduce((total, t) => total + t.studyNanos, 0))}</span><ChevronRight size={16}/>
      </button>)}
    </section>)}
  </>;
}
export function SegmentEditor({ session, tasks }: { session: Session; tasks: TaskInfo[] }) {
  const [rows, setRows] = useState(() => session.sessionTasks.map(t => ({taskId: t.taskId, studyMillis: Math.floor(t.studyNanos / 1e6)})));
  const [studySeconds, setStudySeconds] = useState(String(Math.floor(session.studyNanos / 1e6) / 1000));
  const durationInput = useRef<HTMLInputElement>(null);
  const totalMillis = Math.round(Number(studySeconds) * 1000);
  const taskMillis = rows.reduce((sum, row) => sum + row.studyMillis, 0);
  const exceedsTotal = taskMillis > totalMillis;
  useEffect(() => {
    durationInput.current?.setCustomValidity(exceedsTotal ? "Task durations exceed the session duration. Reduce task times or increase the session duration." : "");
  }, [exceedsTotal]);
  return <div className="segment-editor">
    <label>Study duration (seconds)<input ref={durationInput} name="studySeconds" type="number" min="0" max="9007199" step="0.001" required value={studySeconds} onChange={e => setStudySeconds(e.target.value)} /></label>
    <h3>Session tasks</h3>
    <input type="hidden" name="segments" value={JSON.stringify(rows)} />
    {!rows.length && <p className="muted">No tasks linked to this session.</p>}
    {rows.map((r,i) => <fieldset key={i}><label>Task<select aria-label={`Task ${i + 1}`} value={r.taskId} onChange={e => setRows(rows.map((v,j) => j===i ? {...v,taskId:Number(e.target.value)} : v))}>
      {!tasks.some(t => t.id === r.taskId) && <option value={r.taskId}>Task #{r.taskId}</option>}
      {tasks.filter(t => t.id === r.taskId || !rows.some(row => row.taskId === t.id)).map(t => <option key={t.id} value={t.id}>{t.name}</option>)}
    </select></label>
      <label>Study seconds<input aria-label={`Study seconds for task ${i + 1}`} type="number" min="0" max="9007199" step="0.001" required value={r.studyMillis/1000} onChange={e => setRows(rows.map((v,j) => j===i ? {...v,studyMillis:Math.round(Number(e.target.value)*1000)} : v))}/></label>
      <button type="button" className="text-link" onClick={() => setRows(rows.filter((_,j) => j!==i))}>Remove task</button></fieldset>)}
    <button type="button" className="button" disabled={!tasks.some(t => !rows.some(r => r.taskId===t.id))} onClick={() => { const t=tasks.find(t => !rows.some(r => r.taskId===t.id)); if(t) setRows([...rows,{taskId:t.id,studyMillis:0}]); }}><Plus size={14}/>Add task</button>
    <p className="muted">Task total: {formatDuration(taskMillis * 1e6)} / Session: {formatDuration(totalMillis * 1e6)}</p>
    {exceedsTotal ? <p className="alert error" role="alert">Task durations exceed the session duration. Reduce task times or increase the session duration.</p> : <p className="muted">Unassigned time: {formatDuration((totalMillis - taskMillis) * 1e6)}. Changing the session duration does not automatically change task times.</p>}
  </div>;
}
