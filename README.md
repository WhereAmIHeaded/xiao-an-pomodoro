# Xiao An | Pomodoro Timer & Study Tracker

An independent Java and Spring Boot project for tracking study sessions and time spent on tasks.

## Published repository

The current main branch contains the initial study-tracking data model and contact APIs. Study days group focus sessions, and a session-task join entity records minutes per task. Contact submissions use request validation and MySQL persistence.

## Development progress

The local development project includes timer start/pause/resume/end, task switching, session editing, task management, calendar history, and study streaks. Registration and database-backed login use BCrypt, JWT, CSRF protection, and ownership-scoped access. A React/TypeScript frontend was developed with Codex assistance and integrated with Spring Boot APIs.

These newer modules are pending synchronization to this public repository. The setup below applies to the published backend snapshot.

## Tech stack

Java 21, Spring Boot, Spring MVC, Spring Data JPA, Hibernate, MySQL, Maven Wrapper, and Docker Compose. The local update additionally uses Spring Security, JWT, React, TypeScript, and Vite.

## Run locally

Install JDK 21 and Docker with Docker Compose. Clone the repository and run from its root directory.

```bash
export MYSQL_ROOT_PASSWORD='<choose-a-local-password>'
export DATABASE_PASSWORD="$MYSQL_ROOT_PASSWORD"
./mvnw spring-boot:run
```

The backend uses port 8081 and MySQL is exposed on host port 3307. Spring Boot starts the Compose database service. Windows users can use mvnw.cmd with equivalent environment configuration. Keep credentials outside version control and review schema changes before using existing data.

## Source layout

- tracktime contains the study-tracking entities.
- contactus and contactusinternal contain contact APIs and persistence.
- tool contains shared web configuration, auditing, and exception handling.

Frontend setup and the expanded API guide will be added alongside publication of the corresponding code.
