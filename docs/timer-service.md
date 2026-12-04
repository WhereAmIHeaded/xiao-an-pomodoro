# Local timer and completed records

The Study Place timer lives in `frontend/src/localTimer.ts`. Start, pause, resume,
manual duration adjustment and task switching do not call the timer backend.
Drafts are stored under `xiaoan:timer:v1:<userId>` in localStorage. A Web Lock
restricts a user's timer to one tab; BroadcastChannel and lock retries allow
another tab to take over once the owner closes. Unsupported browsers block the
timer rather than running uncoordinated copies.

A running draft stores accumulated duration plus an in-memory clock anchor.
The UI calculates elapsed wall-clock milliseconds instead of counting interval
callbacks. Background/sleep time counts while the page remains running. Every
second and on visibility/page-hide events, a snapshot is saved locally. Reload
restores only that saved snapshot, paused; no closed-page time is added. Browser
storage failures are visible. Force quit cannot guarantee lossless recovery.
Drafts belong to the signed-in user and this browser profile; signing out retains
the last draft for the same user. Signing in again is required after reload.

The date is the device's local calendar date when Start is clicked. Midnight does
not split the record. A→B→A adds time to A's existing entry. Unassigned time only
increases the session total. Manual adjustments apply the same delta to the
active task, and reject negative task/session totals. Click the displayed time
for a seconds editor (pauses while editing), or use the ±1 minute buttons.

Finish pauses the draft. Before sending, the exact request is saved in `pending`.
Pending drafts cannot resume, switch tasks or change durations. Retry first checks
`GET /api/1.0/study/sessions/submissions/{uuid}` and submits only on 404. Failed
requests retain the draft. Successful responses clear it and remain in Study
Place. A response lost after commit can therefore be recovered without duplicates.

`POST /api/1.0/study/sessions` accepts:

```json
{
  "submissionId": "a5d844b7-1d44-4c78-9368-6e238517400a",
  "studyDate": "2026-12-01",
  "studyMillis": 600000,
  "message": "Chapter one",
  "studyStatus": "GOOD",
  "tasks": [{"taskId": 3, "studyMillis": 500000}]
}
```

The service locks the authenticated user's row, checks idempotency, task ownership,
unique task IDs, nonnegative durations and task sum ≤ session duration. It saves
in one transaction and adds settled whole seconds to the user total. Database
constraints enforce unique submission UUIDs and one task association per session.
The maximum submitted duration is 9,007,199,254 ms (about 104 days), keeping
nanosecond response values within JavaScript's safe integer range.

Records support GET, PATCH, DELETE, and PUT metadata on `/study/sessions/{id}`.
PATCH accepts `studyDate`, `studyMillis`, `message`, `studyStatus`, `clearMessage`,
`clearStudyStatus`, and `tasks`. Null preserves fields; an empty tasks list removes
associations. Editing/deleting updates accumulated user totals transactionally.
The Session Records page also allows manual record creation.

The old server timer start/current/pause/resume/end/switch-task routes have been
removed. Response timestamp fields remain null and pause fields zero for client
compatibility; they are not persisted or used to calculate duration. Task history
first/last timestamp fields are likewise null. Calendar statistics reflect saved
records, not unsubmitted drafts.

## Existing database migration

Stop the application and back up MySQL, then execute
`src/main/resources/db/migration/2026-12-01-local-timer.sql` once before starting
the new code against an old schema. This is a manual one-time migration, not an
automatic Flyway migration. It deletes unfinished sessions and their task links,
preserves completed duration snapshots and StudyDate metadata, merges repeated
task segments and recomputes user totals. It drops the active timer timestamps
and pause totals, adds submission IDs and the task uniqueness constraint.
Hibernate `ddl-auto=update` alone cannot perform this data migration.

On December 1 the local xiaoan database contained 3 completed records and no
unfinished ones; all 3 were retained. The pre-migration private backup is
`.local-backups/before-local-timer-20261201.sql` (ignored by git).

## Verification

- `./mvnw test`: validation, security/identity/CSRF, ownership and workspace tests.
- `TIMER_TEST_URL=jdbc:mysql://localhost:3307/timer_test_local TIMER_TEST_USER=... TIMER_TEST_PASSWORD=... ./mvnw -Dtest=TimerDatabaseTest test`:
  explicitly disposable MySQL schema; Hibernate creates/drops its tables. Tests
  reload, rollback, duration edits, deletion and concurrent duplicate submission.
- `cd frontend && npm test && npm run build && npm run lint`.
- With local services running: `XIAOAN_LIVE_TEST=1 npx playwright test e2e/local-timer.spec.ts`.
