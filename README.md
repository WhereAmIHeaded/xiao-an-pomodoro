# Xiao An | Pomodoro Timer Backend

A Java 21 and Spring Boot backend for a study tracker. The project models study days, focus sessions, and tasks in MySQL with Spring Data JPA.

## Current scope

- Study days group focus sessions. A session-task join entity records minutes per task and enforces one record per session and task pair.
- Contact submission endpoints validate request bodies and store messages in MySQL.
- The time-tracking module currently contains the data model. Timer endpoints, user registration, and authentication are planned.

## Run locally

Use JDK 21 and Docker with Docker Compose. From the repository root, choose a local-only MySQL password and run:

```bash
export MYSQL_ROOT_PASSWORD='<choose-a-local-password>'
export DATABASE_PASSWORD="$MYSQL_ROOT_PASSWORD"
./mvnw spring-boot:run
```

The application uses port 8081. The MySQL container exposes port 3307 on the host. Spring Boot starts the Compose service and Hibernate updates the local schema. On Windows, use the Maven wrapper script `mvnw.cmd` and set the same environment variables in your shell.

## Source layout

- `tracktime` contains the study tracking entities.
- `contactus` and `contactusinternal` contain contact APIs and persistence.
- `tool` contains shared web configuration, auditing, and exception handling.
