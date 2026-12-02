# AI IDE Execution Prompt — Trith (`EXEC-01` / `T-01.1`)

- **Role:** Senior Java & DevSecOps Engineer. **Developer:** Trith | **Task:** `T-01.1` (3 pts) | **Branch:** `feat/trith/t-01-1-foundation-scaffold`.
- **Context Loading:** Read `AGENTS.md`, `DOC/PROJECT_CONTEXT_INDEX.md`, `DOC/05-TEAM-IMPLEMENTATION-PLAN/TEAM/TRITH-TODO.md`, `DOC/02-TECHNICAL-ARCHITECTURE/02-TECHNOLOGY-STACK-AND-DECISION-MATRIX.md`, `18-ENVIRONMENTS-DOCKER-AND-DEPLOYMENT-PLAN.md`, `19-REPOSITORY-STRUCTURE-AND-ENGINEERING-STANDARDS.md`.
- **Env & Branch Check:** Verify `java -version` (or `$env:JAVA_HOME`), `docker info`, `git status`. Create `feat/trith/t-01-1-foundation-scaffold` from `main`.
- **Scope & Owned Files:** `mvnw*`, `.mvn/wrapper/*`, `pom.xml` (Java 21, Spring Boot 3.5.x, Web, Security, Thymeleaf, JPA, Flyway + `flyway-database-postgresql`, WebSocket, ZXing, `razorpay-java`, SpringDoc, Testcontainers PG 16), `compose.yaml` (`postgres:16-alpine`), `.env.example`, `.gitignore`, `application*.yml` (`ddl-auto=validate`), `V1__init.sql`, `RestoOsApplication.java`, `RestoOsApplicationTests.java`.
- **Exclusions:** No auth/RBAC (`T-02.1`), no menu/QR (`T-02.2`), no `shared`/`audit` (`T-01.2`), no UI tokens (`T-01.3`), no dataset import.
- **Skills:** `create-spring-boot-java-project`, `java-springboot`, `postgresql-best-practices`, `restoos-java-engineering`, `restoos-database-migrations`, `restoos-slice-execution`.
- **Tests & Done:** Run `./mvnw test` (Testcontainers PG 16 boot + Flyway `V1` check). Update `PROGRESS/TRITH-PROGRESS.md`. Open PR for Bhavin's review. **Stop after `T-01.1`.**

