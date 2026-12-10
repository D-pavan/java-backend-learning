# 01 · Servlet + JDBC

A users management app written without a framework: plain Servlets on Tomcat 11, plain JDBC to MySQL,
and a small HTML/CSS/JS front end served from the same war.

I wanted to see what Spring actually does for me before using it, so everything Spring would normally hide
is written by hand here: wiring objects together, routing requests, sessions and CSRF, role checks, turning
exceptions into HTTP responses, reading config, and talking to the database.

![Admin dashboard](assets/dashboard_admin.png)

## What it does

- Sign up, sign in and sign out with a session cookie. Every write request needs a CSRF token.
- Two roles. An `ADMIN` manages everyone; a `USER` sees and edits only their own profile.
- Admins can list and filter users, create them with a role, edit, deactivate, change role and delete.
- Everyone can change their own password and upload a profile picture (PNG, JPEG, GIF or WEBP, max 2 MB).
- The last active admin can never be demoted, deactivated or deleted.
- Data lives in MySQL, or in memory when `REPOSITORY_TYPE=memory` (handy when MySQL isn't around).

| Sign in | Create a user | Delete a user |
|---|---|---|
| ![Sign in](assets/login.png) | ![Create a user](assets/add_user.png) | ![Delete a user](assets/delete_user.png) |

## How I built it

I built it in small steps, getting each one working before moving on:

1. **Maven project and config.** A `.env` loader and `AppConfig` that merges env vars, `.env` and
   per-profile properties files (`dev`, `prod`).
2. **Logging.** SLF4J with Logback, one config per profile, and a request id on every log line.
3. **Tomcat.** A `ServletContextListener` starts the app; servlets and filters are registered from code.
4. **Domain and in-memory storage.** `User`, `Role`, the repository interfaces and a map-based implementation.
5. **Validation and exceptions.** Checked exceptions grouped by HTTP meaning (400, 401, 403, 404, 409).
6. **Passwords.** PBKDF2 hashes with a per-user salt, and the first admin seeded from env vars.
7. **Security.** Session login, CSRF filter and an `AccessPolicy` that the services call.
8. **Services, DTOs and controllers.** A `BaseController` that routes PATCH (`HttpServlet` has no `doPatch`)
   and maps exceptions to one JSON error shape.
9. **A custom Maven plugin** that fails the build when a required env key is missing.
10. **Deploying to a real Tomcat**, then the web UI and profile pictures.
11. **MySQL.** A HikariCP pool, a tiny `SqlRunner` (my own mini `JdbcTemplate`), JDBC repositories and a
    schema created at startup. Repository tests run against H2 in MySQL mode.

## How it fits together

```
filters (request id, access log, auth, CSRF)
   → controllers        web/controller     JSON in and out, HTTP status codes
   → services           service            business rules, access checks
   → repositories       repository         memory or JDBC, picked by REPOSITORY_TYPE
   → MySQL              users, avatars     (HikariCP pool)
```

`AppContext` is the one place that creates and wires every object. Controllers only talk to services, and only
services talk to repositories; `LayerRulesTest` fails the build if that slips.

In MySQL, `users` only holds an `avatar_id`. The picture's type, size, upload time and bytes live in `avatars`,
so listing users never loads images.

## Requirements

- Java 25 and Maven 3.9+
- MySQL 8 (not needed with `REPOSITORY_TYPE=memory`)
- Tomcat 11 for prod. In dev, Cargo downloads it.

## Setup

```bash
# once: install the env-check plugin the build uses
(cd tools/env-check-maven-plugin && mvn install)

cp .env.example .env   # then fill in DB_* and ADMIN_*
```

Create the MySQL user once. The database and tables are created on first start.

```sql
CREATE USER 'usermanagement'@'localhost' IDENTIFIED BY 'choose-a-password';
GRANT ALL PRIVILEGES ON usermanagement.* TO 'usermanagement'@'localhost';
```

| Key | Default | Meaning |
|---|---|---|
| `APP_PROFILE` | `dev` | `dev` or `prod` |
| `LOG_LEVEL` | `INFO` | level of the app's own loggers |
| `LOG_DIR` | `./logs` | where the log file goes |
| `REPOSITORY_TYPE` | `jdbc` | `jdbc` (MySQL) or `memory` |
| `DB_URL` | | e.g. `jdbc:mysql://localhost:3306/usermanagement?createDatabaseIfNotExist=true` |
| `DB_USERNAME` / `DB_PASSWORD` | | MySQL account |
| `DB_POOL_MAX_SIZE` | `10` | max connections in the pool |
| `SESSION_TIMEOUT_MINUTES` | `30` (prod `15`) | idle session timeout |
| `SESSION_COOKIE_SECURE` | `false` (prod `true`) | send the cookie over HTTPS only |
| `SELF_REGISTRATION_ENABLED` | `true` (prod `false`) | allow `POST /api/auth/register` |
| `PASSWORD_MIN_LENGTH` | `8` (prod `12`) | minimum length for new passwords |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | | first admin, created when there are no users |
| `ADMIN_NAME` | `Administrator` | first admin's name |

Real environment variables win over `.env`. `mvn validate` fails if the active profile is missing a key it needs:
the DB keys whenever `REPOSITORY_TYPE` is `jdbc`, plus the admin keys and `LOG_DIR` in prod.
Check prod from a dev machine with `-Denv-check.profile=prod`, or skip once with `-Denv-check.skip=true`.

## Run

```bash
# dev: http://localhost:9090/
mvn package cargo:run

# prod: deploy the war to an installed Tomcat 11
mvn -Pprod clean package
cp deploy/tomcat/setenv.sh.example $CATALINA_HOME/bin/setenv.sh   # fill in, chmod 600
cp target/users-management.war $CATALINA_HOME/webapps/
cd $CATALINA_HOME && bin/startup.sh
```

In prod the app runs under its context path, e.g. `http://host:9080/users-management/`
(the port comes from Tomcat's `conf/server.xml`).

## API

| Method | Path | Who |
|---|---|---|
| GET | `/health` | anyone |
| POST | `/api/auth/register` | anyone (if enabled) |
| POST | `/api/auth/login` | anyone |
| POST | `/api/auth/logout` | signed in |
| GET | `/api/auth/me` | signed in |
| GET | `/api/users?role=&active=` | ADMIN |
| POST | `/api/users` | ADMIN |
| GET | `/api/users/{id}` | ADMIN or self |
| PUT / PATCH | `/api/users/{id}` | ADMIN or self (only ADMIN changes `active`) |
| PATCH | `/api/users/{id}/role` | ADMIN, not on themselves |
| PATCH | `/api/users/{id}/password` | self |
| DELETE | `/api/users/{id}` | ADMIN |
| PUT / GET / DELETE | `/api/users/{id}/avatar` | ADMIN or self |

Writes need the `X-CSRF-Token` header; the token comes back from login and `/api/auth/me`.
Errors always look like `{status, code, message, errors[], path, timestamp}`.

```bash
curl -c cookies.txt -X POST localhost:9090/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"change-me-123"}'      # note the csrfToken

curl -b cookies.txt localhost:9090/api/users

curl -b cookies.txt -X POST localhost:9090/api/users \
  -H 'Content-Type: application/json' -H "X-CSRF-Token: $TOKEN" \
  -d '{"name":"Ann","email":"ann@example.com","password":"ann-pass-123"}'
```

## Tests

```bash
mvn test                                        # 208 tests, JDBC ones against H2
(cd tools/env-check-maven-plugin && mvn test)
```

## What I'd hand over to Spring

Writing these by hand is what made them click, and they're exactly what the Spring version will replace:

- `AppContext` (manual dependency injection) → the Spring container
- `BaseController`, `PathParams`, `WebAppRegistrar` → `@RestController` and request mapping
- `AuthFilter`, `CsrfFilter`, `AccessPolicy`, the session handling → Spring Security
- `ExceptionMapper` → `@ControllerAdvice`
- `AppConfig` and the `.env` loader → Spring profiles and `application.yml`
- `SqlRunner` and the JDBC repositories → Spring Data JPA, and `schema.sql` → migrations
