# Editing study records

Session Records supports adding, editing and deleting personal records. A record
contains a calendar date, total duration, per-task accumulated durations, optional
reflection and rating. It has no editable start/end/pause timestamps.

Use **Timing & task corrections** to change the date, total study seconds and task
seconds. Each task appears once; task totals cannot exceed the session total.
Removing a task association preserves the task itself. Null PATCH fields are
ignored, empty strings are explicit input and an empty task list clears the list.
User totals and calendar/task statistics update after successful changes.

An active draft is adjusted locally by clicking the timer or using ±1 minute.
Changes also affect the active task; values cannot become negative. Finished
records cannot be reopened as server timers. See [timer-service.md](timer-service.md).
