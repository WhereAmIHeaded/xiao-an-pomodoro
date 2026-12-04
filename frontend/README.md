# Xiao An frontend

React + TypeScript + Vite. A responsive study workspace connected to the existing Spring Boot API. No mock application data.

## Run locally

From the repository root, with JDK 21, Docker/MySQL and your existing local database/JWT configuration:

```sh
./mvnw spring-boot:run
```

In another terminal:

```sh
cd frontend
npm ci
npm run dev
```

Open **http://localhost:5173**. Vite requires this port and forwards `/api` to `http://localhost:8081`. To change the backend target, copy `.env.example` to `.env.local` and set `BACKEND_URL`. No frontend secrets are needed. The backend imports the repository's ignored `.env.local`; never copy its contents into frontend configuration.

For a deployment, serve the compiled `dist` directory with an HTTPS reverse proxy forwarding `/api` to Spring Boot. Vite's development proxy is not part of the production build. Google Fonts is optional; local sans-serif fallbacks work offline.

## Features and boundaries

- Sign in/register; JWT and user display data are stored in sessionStorage for this tab. Refresh restores sign-in until the JWT expires (24 hours after issuance); logout clears the stored login. Closing the tab ends this storage session.
- Home calendar and a separate **Start a session** block. **Study by timer** is
  the only available study method; no future modes are presented as working.
- Task creation and a complete task shelf. Drag tasks into the session task box,
  or use the Choose button on touch/keyboard. No task IDs need to be entered.
  Dropping another task during a running/paused session switches the active segment.
- Circled calendar days have at least one actual session. Click any day for all
  sessions and their sequential task segments, including repeated tasks.
- Streaks count consecutive calendar dates containing sessions, including active
  sessions. Current streak ends today or yesterday; a gap resets it. Calendar
  dates follow each stored StudyDate; the current-day boundary uses device timezone.
- Click a task segment/name for total focused/pause time, distinct study days,
  distinct sessions, task-segment count, first/last study timestamps and daily totals.
  A→B→A means three segments overall, two segments for A, and one session for A.
- **Task records** stacks Not started, In progress and Completed vertically in the
  page scroll, rendering every matching task. Completed tasks are grouped by local
  completion date, newest first. Each focus-shelf row has a completion checkbox
  and a persistent status selector. Completed tasks stay on the shelf until a
  later study date with a session exists; they remain in Task records and history. Reusing a completed task resumes In progress.
- Session records support metadata/timing/date corrections and deletion. Advanced
  task interval editing uses named task selectors and timestamp/duration fields.
  Paused sessions must be resumed or ended before editing task intervals.
- Deleting or moving the last session cleans up the now-empty StudyDate in the
  same transaction. Dates without sessions never produce calendar markers.
- Public and authenticated internal contact forms remain available. Contact GET
  endpoints return descriptive text, so there is no fabricated message inbox.

## Authentication and API contract

`src/services/api.ts` centralizes all network calls under `/api/1.0`. API path versions `1` and `1.0` normalize under the existing Spring API version parser. Every write, including login/register, obtains `GET /csrf-token/public`, sends its returned `headerName`/`token` and includes cookies. Protected calls also send `Authorization: Bearer ...`. JWT, CSRF and ownership checks remain enabled. Workspace endpoints were added for the requested task/calendar features; timer accounting was retained, with empty-day cleanup and completion timestamp consistency added.

| Method | Path after `/api/1.0` | Request |
| --- | --- | --- |
| GET | `/csrf-token/public` | None |
| POST | `/auth/login/public` | `username`, `password` |
| POST | `/auth/register/public` | `name`, `email`, `password`, optional `mobileNumber` |
| POST | `/study/startASession?timezone=IANA_ZONE` | Optional `taskId` |
| GET | `/study/sessions/current` | 404 means no unfinished session |
| GET | `/study/sessions/{id}` | Owned session ID |
| POST | `/study/sessions/{id}/pause`, `/resume` | None |
| POST | `/study/sessions/{id}/end` | Optional `message`, `studyStatus` |
| POST | `/study/sessions/{id}/switch-task` | `taskId` |
| PUT | `/study/sessions/{id}/metadata` | `message`, `studyStatus`; null clears |
| PATCH | `/study/sessions/{id}` | Partial timing/metadata/segment fields; explicit clear flags |
| DELETE | `/study/sessions/{id}` | None; 204 response |
| GET | `/study/tasks` | All owned tasks |
| POST | `/study/tasks` | `name` |
| PATCH | `/study/tasks/{id}/status` | `status`: `NEW`, `IN_PROGRESS`, `COMPLETED` |
| GET | `/study/tasks/{id}` | Owned task, totals and date/session history |
| GET | `/study/calendar?timezone=IANA_ZONE` | Nonempty dates and current/longest streak |
| GET | `/study/days/{date}/sessions` | All owned sessions for ISO date |
| POST | `/contacts/public` | `name`, `email`, `subject`, `message` |
| POST | `/contacts/internal` | Same plus `position`; authentication required |

Session responses include `id`, `lifecycle` (`RUNNING`, `PAUSED`, `ENDED`), `studyDate`, absolute timestamps, `studyNanos`, `pauseNanos`, metadata, active `taskId` and `sessionTasks`. Rating values are `GOOD`, `MEDIUM`, `BAD`. One second is 1,000,000,000 nanoseconds. IDs and explicit nanosecond edits must fit JavaScript safe integers. All server validation errors appear in the UI.

## Verify

```sh
npm run build
npm run lint
npm test
npx playwright install chromium
# Opt-in: real API test creates a uniquely named test account and deletes its session.
XIAOAN_LIVE_TEST=1 npm run test:e2e
```

The live browser test requires the frontend and a working backend/database. `XIAOAN_BASE_URL` can target another Vite instance for isolated integration checks. Generated test accounts and their two tasks remain because no delete-user/task endpoint is exposed. The test deletes its own study session. There is no fixture or fake timer substituted for the real API.
