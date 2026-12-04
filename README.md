# Xiao An

Xiao An is a Java/Spring Boot backend for tracking study sessions. It also
contains registration/login and public/internal contact-message endpoints.
The current source uses Java 21, Spring Boot 4.1.1, Spring Security, Spring
Data JPA, MySQL, and Maven.

## Start here

- [Study timer implementation walkthrough](docs/timer-service.md): the request
  path, each service method, timing calculations, and persistence.
- [Timer API and migration notes](docs/study-timing.md): request bodies,
  lifecycle rules, time units, and database-test setup.
- [Session editing](docs/session-editing.md): sequential task segments, task switching, timing corrections, reopening, and deletion.
- [Authentication](docs/security.md): login, JWT, Basic authentication, and CSRF.

## Request flow

```text
HTTP request
  → Spring Security (authentication and CSRF)
  → Controller (HTTP mapping and request validation)
  → Service (ownership, business rules, transactions)
  → Spring Data JPA Repository
  → Hibernate → MySQL
  → response DTO → JSON
```

Application controllers receive the `/api/{version}` prefix from `WebConfig`.
Timer routes use `/api/1/study`. Each study session supports sequential task
segments: switch tasks live, return to the same task later, and edit segment
history without allowing overlaps. Controllers obtain the caller's ID from the
authenticated principal; timer request bodies do not choose their owner.

## Source map

| Package | Responsibility |
| --- | --- |
| `auth` | Registration, login, user DTOs, and user repository |
| `security` | Password authentication, JWT validation, CSRF, and access rules |
| `studyByTimer` | Session endpoints, timer business logic, clock, and repositories |
| `entity` | JPA models, relationships, and duration conversion |
| `dto` | Timer requests and `SessionResponse` |
| `contactus`, `contactusinternal` | Contact-message endpoints and persistence |
| `tool` | Web configuration, auditing, and exception handling |

The contact GET handlers currently return descriptive strings; they do not
query stored messages. The timer API can reference an existing owned task,
and the workspace controller exposes task creation/status, calendar summaries, per-date sessions and task study history.

## Local development

Use JDK 21 and a configured MySQL database. The application listens on port
8081 in the checked-in configuration. Supply database settings and the JWT
signing key locally; do not commit credentials. Standard environment overrides
are `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, and `JWT_SECRET`. The optional ignored
`.env.local` file uses Java properties syntax.

```sh
./mvnw spring-boot:run
```

The current `application.properties` uses `ddl-auto=update`. Review the
[migration notes](docs/study-timing.md#迁移与历史数据) before using an existing
database; schema auto-update does not establish that historical data is valid.

## Verification

Run the isolated security and timer-rule tests:

```sh
./mvnw -o -Dtest=SessionEditingTest,SecurityFlowTest,TimerRulesTest test
```

Remove `-o` if Maven dependencies need downloading. MySQL integration tests
require a separate disposable database and explicit `TIMER_TEST_URL`; see the
[test instructions](docs/study-timing.md#测试). They use `create-drop`.

Test sources describe intended checks, not proof of a successful current run.
Optional task validation, session editing, and HTTP security checks are covered by
`TimerRulesTest`, `SessionEditingTest`, and `SecurityFlowTest`.

## Frontend

The React + TypeScript study workspace is in [`frontend/`](frontend/README.md).
With the backend running on port 8081:

```sh
cd frontend
npm ci
npm run dev
```

Open http://localhost:5173. The frontend uses the existing JWT and CSRF flow
through a Vite development proxy. See the frontend README for API coverage,
verification commands, deployment notes and current backend limitations.
