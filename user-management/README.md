# user-management

One app, built twice. First with plain Servlets and JDBC, then with Spring and Hibernate.
Doing it by hand first shows what the framework is really doing, because by then I've already written that part myself.

![UserHub admin dashboard](01-servlet-jdbc/assets/dashboard_admin.png)

| # | Project | Stack | Status |
|---|---|---|---|
| 01 | [01-servlet-jdbc](01-servlet-jdbc/) | Java 25, Servlets 6.1 on Tomcat 11, JDBC + HikariCP, MySQL 8, Maven | done |
| 02 | 02-spring-hibernate | Spring Boot, Spring MVC, Spring Data JPA / Hibernate, MySQL 8 | next |

Each project has its own README and build.

## The app

A REST API and a small web UI for managing user accounts.

- Two roles, `ADMIN` and `USER`. The first admin is created at startup from environment variables.
- Sign up, sign in and sign out with a session cookie, and a CSRF token on every write.
- Admins manage all users; a user manages only their own profile, password and picture.
- The last active admin can't be demoted, deactivated or deleted.
- Passwords are stored as salted PBKDF2 hashes and never logged or returned.
- Every error has the same JSON shape: `{status, code, message, errors[], path, timestamp}`.

## Same app, two ways

| | 01 · by hand | 02 · with a framework |
|---|---|---|
| HTTP | `HttpServlet`, own routing, filters | `@RestController`, Spring MVC |
| Wiring | manual DI in `AppContext` | Spring container |
| Database | JDBC, `PreparedStatement`, own `SqlRunner`, `schema.sql` | Spring Data JPA, Hibernate, migrations |
| Security | own session auth, CSRF filter, access policy | Spring Security |
| Config | own `.env` loader and profiles | Spring profiles, `application.yml` |
| Errors | `ExceptionMapper` | `@ControllerAdvice` |
| Build and deploy | war on Tomcat, own Maven plugin | Spring Boot |
