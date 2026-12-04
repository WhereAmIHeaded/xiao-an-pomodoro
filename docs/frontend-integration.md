# Frontend integration

Run Spring Boot on port 8081 and `cd frontend && npm run dev` on port 5173.
Vite proxies `/api` to the backend. Authentication uses JWT plus the existing
CSRF cookie/header handling for writes.

The Study Place timer uses browser-local drafts. Backend requests are for saved
records, tasks and calendar data; no timer progress is periodically uploaded.
A new draft is submitted with `POST /api/1.0/study/sessions` only when finished.
See [timer-service.md](timer-service.md) for the full contract and migration.

Calendar and task totals include saved records only. A draft survives sign-out
and reload in the same browser, but requires signing in as the same user to
recover. Restored drafts are paused. One tab per user controls the local timer;
separate browsers/devices have independent drafts.
