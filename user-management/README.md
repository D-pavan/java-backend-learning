# user-management

One app, built twice: first with plain Servlets and JDBC, then with Spring and Hibernate.
Writing it by hand first makes it clear what the framework is doing in the second version.

![UserHub admin dashboard](01-servlet-jdbc/assets/dashboard_admin.png)

| # | Project | Stack |
|---|---|---|
| 01 | [01-servlet-jdbc](01-servlet-jdbc/) | Servlets on Tomcat 11, JDBC + HikariCP, MySQL 8 |
| 02 | [02-spring-hibernate](02-spring-hibernate/) | Spring Boot, Spring Security, Spring Data JPA / Hibernate, Flyway, MySQL 8 |

## The app

A REST API and a small web UI for managing user accounts.

- Roles `ADMIN` and `USER`; the first admin is created at startup from env vars.
- Session login with a CSRF token on every write.
- Admins manage all users; a user manages only their own profile, password and picture.
- The last active admin can't be demoted, deactivated or deleted.

Each project has its own README with setup and run steps.
