# Xiao An — Study Timer & Task Tracker

## Project Overview

I built Xiao An to solve a problem in my own study routine: keeping track of how much time I spend on each task. I use it for my own studying and plan to maintain it long term.

**Development status:** This public branch contains the initial Spring Boot data model and contact APIs. The full-stack workspace described below is implemented locally and is awaiting publication.

**Local stack:** React, TypeScript, Java 21, Spring Boot, Spring Security, Spring Data JPA, MySQL

## Core Features & Demo

- **Study by Timer:** Count up, pause or resume, and adjust elapsed time. Refreshing restores the active draft in a paused state.
- **Task tracking:** Manage tasks and switch between them during a session. A → B → A adds both periods to A’s total.
- **Study records:** Save completed sessions with optional notes and ratings, add or edit past records, and review calendar activity, streaks, and per-task totals.

**Local demo flow:** Pick a task → start the timer → switch tasks → refresh and resume → finish and review the saved session.

## System Architecture

React and TypeScript run the active timer in the browser and keep a draft in browser storage. On finish, the Spring Boot API receives the study date, session duration, and time per task. Spring Data JPA persists completed records in MySQL.

## Development Milestones

| Milestone | Status | Scope |
| --- | --- | --- |
| P0 — Study workspace | Implemented locally | Accounts, tasks, count-up timer, and study history |
| P1 — Timer reliability | Implemented locally | Draft recovery, single-tab control, and retry-safe saves |
| P2 — Pomodoro mode | Planned | A separate countdown mode with focus rounds and scheduled breaks |
| P3 — Production readiness | Planned | AWS deployment, CI, repeatable database migrations, and basic monitoring |

## Engineering Highlights

- **Draft recovery:** Store drafts per account in localStorage and coordinate timer ownership across tabs with Web Locks and BroadcastChannel.
- **Retry-safe saves:** Reuse a UUID submission ID to recover a saved record after a lost response. Use a transaction and a per-user database write lock to update the session and study total together.
- **Server-side checks:** Use JWT authentication and CSRF tokens for writes, check session and task ownership, and reject task durations that exceed the session duration.

## Testing & Reliability

The local version includes JUnit and MockMvc tests for security and validation, Vitest tests for timer calculations and API behavior, and Playwright scenarios for UI and live save retries. The opt-in MySQL suite checks ownership, rollback, and concurrent retries on a disposable database.

## Limitations & Roadmap

Active drafts stay in the current browser and require Web Locks and BroadcastChannel. Saved records keep accumulated task durations. The current model omits task-switch timestamps and pause history. Pomodoro mode is next, followed by production readiness and AWS deployment.

## Getting Started

For the **currently published backend**, install JDK 21 and Docker with Docker Compose. Run from the repository root:

~~~sh
export MYSQL_ROOT_PASSWORD='<choose-a-local-password>'
export DATABASE_PASSWORD="$MYSQL_ROOT_PASSWORD"
./mvnw spring-boot:run
~~~

The backend uses port 8081. The local full-stack workspace and its frontend setup will be published together.
