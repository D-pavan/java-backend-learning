# 02 · Spring + Hibernate

The same users management app as [01-servlet-jdbc](../01-servlet-jdbc/), rebuilt with Spring Boot.
Same REST API, same web UI, same rules. The difference is that the parts I wrote by hand in 01 are now
done by Spring.

## What changed from 01

- Wiring, routing and JSON: Spring container and `@RestController` instead of `AppContext` and `BaseController`.
- Config: `application.yml` with `dev` / `prod` profiles; `.env` is still read, with the same keys.
- Database: Spring Data JPA + Hibernate, schema managed by Flyway.
- Security: Spring Security for session login, CSRF and `@PreAuthorize` role checks.
- Errors and validation: `@RestControllerAdvice` and Bean Validation.
- Concurrency: optimistic locking (`@Version`) and a row lock for the last-admin rule.
- Logging: an AOP aspect writes the service log lines and times every service call.
- Health: Spring Boot Actuator at `/health`.

## Stack

Java 25, Spring Boot 4, Spring Security, Spring Data JPA / Hibernate, Flyway, MySQL 8, Maven.
Packaged as a WAR and deployed to Tomcat 11 (Cargo downloads it in dev).

## Setup

Create `.env` from the example and fill in `DB_*` and `ADMIN_*`:

```bash
cp .env.example .env
```

The app uses its own database, `userhub_spring`. Give your MySQL user access once, as root (`sudo mysql`):

```sql
GRANT ALL PRIVILEGES ON userhub_spring.* TO 'usermanagement'@'localhost';
```

The database is created on first start (`createDatabaseIfNotExist=true` in `DB_URL`) and Flyway creates the tables.

## Run

```bash
mvn package cargo:run                         # http://localhost:9090
APP_PROFILE=local,dev mvn package cargo:run   # no MySQL, in-memory H2
```

To deploy on your own Tomcat, copy `target/users-management.war` to `webapps/ROOT.war` and set the env vars
(or `-DENV_FILE=/path/to/.env`).

## Configuration

| Key | Default | Notes |
|---|---|---|
| `APP_PROFILE` | `dev` | `dev`, `prod`, or `local` (H2) |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | | MySQL connection |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME` | | first admin, created when there are no users; required in `prod` |
| `SESSION_TIMEOUT_MINUTES` | `30` (prod `15`) | |
| `SESSION_COOKIE_SECURE` | `false` (prod `true`) | |
| `SELF_REGISTRATION_ENABLED` | `true` (prod `false`) | |
| `PASSWORD_MIN_LENGTH` | `8` (prod `12`) | |
| `LOG_LEVEL`, `LOG_DIR` | `INFO`, `./logs` | |

## API

| Method | Path | Who |
|---|---|---|
| GET | `/health` | anyone |
| POST | `/api/auth/register`, `/api/auth/login` | anyone |
| POST | `/api/auth/logout` · GET `/api/auth/me` | signed in |
| GET, POST | `/api/users` | ADMIN |
| GET, PUT, PATCH | `/api/users/{id}` | ADMIN or self |
| PATCH | `/api/users/{id}/role` | ADMIN |
| PATCH | `/api/users/{id}/password` | self |
| DELETE | `/api/users/{id}` | ADMIN |
| PUT, GET, DELETE | `/api/users/{id}/avatar` | ADMIN or self |

Writes need the `X-CSRF-Token` header (returned by login and `/me`). Errors use one JSON shape:
`{status, code, message, errors[], path, timestamp}`.

## Tests

```bash
mvn verify
```

Tests run on H2 in MySQL mode with the same Flyway migrations, so no MySQL is needed. They cover the
repositories, services (including concurrent updates), security rules, the full API flow, and ArchUnit layer rules.
