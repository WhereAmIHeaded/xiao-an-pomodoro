# Xiao An — Study Timer & Task Tracker

## Project Overview

I built Xiao An to solve a problem in my own study routine: keeping track of how much time I spend on each task. I use it for my own studying and plan to maintain it long term.

**Stack:** React, TypeScript, Java 21, Spring Boot, Spring Security, Spring Data JPA, MySQL. This repository contains both the frontend and backend.

## Core Features & Demo

- **Study by Timer:** Count up, pause or resume, and adjust elapsed time. Refreshing restores the active draft in a paused state.
- **Task tracking:** Manage tasks and switch between them during a session. A → B → A adds both periods to A’s total.
- **Study records:** Save completed sessions with optional notes and ratings, add or edit past records, and review calendar activity, streaks, and per-task totals.

**Try it locally:** Pick a task → start the timer → switch tasks → refresh and resume → finish and review the saved session.

## System Architecture

React and TypeScript run the active timer in the browser and keep a draft in browser storage. On finish, the Spring Boot API receives the study date, session duration, and time per task. Spring Data JPA persists completed records in MySQL.

## Development Milestones

| Milestone | Status | Scope |
| --- | --- | --- |
| P0 — Study workspace | Implemented | Accounts, tasks, count-up timer, and study history |
| P1 — Timer reliability | Implemented | Draft recovery, single-tab control, and retry-safe saves |
| P2 — Pomodoro mode | Planned | A separate countdown mode with focus rounds and scheduled breaks |
| P3 — Production readiness | Planned | AWS deployment, CI, repeatable database migrations, and basic monitoring |

## Engineering Highlights

- **Draft recovery:** Store drafts per account in localStorage and coordinate timer ownership across tabs with Web Locks and BroadcastChannel.
- **Retry-safe saves:** Reuse a UUID submission ID to recover a saved record after a lost response. Use a transaction and a per-user database write lock to update the session and study total together.
- **Server-side checks:** Use JWT authentication and CSRF tokens for writes, check session and task ownership, and reject task durations that exceed the session duration.

## Testing & Reliability

- **JUnit and MockMvc:** Security, request validation, and workspace rules. Run the backend suite with `./mvnw test`.
- **Vitest and Playwright:** Run `npm test` from `frontend/` for timer and API tests. With Vite and Chromium installed, `npm run test:e2e` runs the browser suite. The workspace scenario mocks the API. Set `XIAOAN_LIVE_TEST=1` to include the live timer scenario against a test backend and database.
- **Opt-in MySQL:** Tests cover ownership, rollback, and concurrent submission retries. Set `TIMER_TEST_URL`, `TIMER_TEST_USER`, and `TIMER_TEST_PASSWORD` for a disposable MySQL database with `timer_test` in its URL. The suite creates and drops tables.

## Limitations & Roadmap

Active drafts stay in the current browser and require Web Locks and BroadcastChannel. Saved records keep accumulated task durations. The current model omits task-switch timestamps and pause history. Pomodoro mode is next, followed by production readiness and AWS deployment.

## Getting Started

Use JDK 21, Node.js 24 with npm, and Docker with Docker Compose. Use a fresh database for the first run. If upgrading an older database, back it up and review the [manual migration](src/main/resources/db/migration/2026-12-01-local-timer.sql) first.

1. In the repository root, set the local MySQL password in an ignored `.env` file:

   ~~~dotenv
   MYSQL_ROOT_PASSWORD=<choose-a-local-password>
   MYSQL_DATABASE=xiaoan
   ~~~

2. In the ignored root `.env.local` file, configure Spring Boot:

   ~~~properties
   DATABASE_USERNAME=root
   DATABASE_PASSWORD=<same-local-password>
   JWT_SECRET=<generate-with-openssl-rand-hex-32>
   ~~~

3. Run `./mvnw spring-boot:run` from the repository root. Spring Boot starts the Compose database. The API runs on port 8081 and the local MySQL port is 3307.
4. Open another terminal from the repository root:

   ~~~sh
   cd frontend
   npm ci
   npm run dev
   ~~~

5. Open [http://localhost:5173](http://localhost:5173). Vite proxies API requests to port 8081.
