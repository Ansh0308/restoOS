# Progress and Handoff — RestoOS Phase 03 & `IMP-1.1` Pre-Implementation Handoff

**Document Status:** `REVIEW REQUIRED`  
**Current Phase:** Phase 03 Finalisation → Pre-Implementation Handoff (`IMP-1.1`)  
**Last Updated:** 2026-12-02  
**Owner Approval Status:** `PENDING FINAL LOGO ARTWORK & PRE-IMPLEMENTATION SIGN-OFF`  

---

## 1. Repository & Git State
- **Branch:** `main` (Phase 01 `ef1a252` & Phase 02 `dbc87a5` pushed to `origin/main`).
- **Uncommitted Local Changes:** `DOC/03-DESIGN-SYSTEM/` (25 docs + 13 SVGs), `DOC/PROJECT_CONTEXT_INDEX.md`, plus untracked synthetic dataset `RESTOOS-DEMO-DATA/` & zip (generated separately—do not modify).
- **Implementation Status:** `NOT STARTED`.

## 2. Exact First Implementation Slice: `IMP-1.1` (from `23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md`)

| Attribute | Specification |
|---|---|
| **Objective** | Establish the Java 21 + Spring Boot 3.5.x Modular Monolith project skeleton, Docker Compose PostgreSQL 16 environment, and Flyway baseline migration. |
| **Approved Scope** | Maven Wrapper (`mvnw` / `mvnw.cmd`), `pom.xml`, `compose.yaml` (`postgres:16-alpine` + persistent volume + `pg_isready` health check), `application.yml` (`dev`/`test`/`prod` profiles, env-var placeholders), `V1__init.sql` Flyway baseline, health/boot test with Testcontainers. |
| **Required Env Checks (First Action in `IMP-1.1`)** | Verify `java -version` (JDK 21), `javac -version`, `JAVA_HOME`, `where java`, Docker Engine, Docker Compose, Git, available port `5432`, and `git status`. |
| **Expected Files** | `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/*`, `compose.yaml`, `.env.example`, `.gitignore`, `src/main/java/com/restoos/RestoOsApplication.java`, `src/main/resources/application*.yml`, `src/main/resources/db/migration/V1__init.sql`, `src/test/java/com/restoos/RestoOsApplicationTests.java`. |
| **Security & Config Boundaries** | Zero hardcoded DB/Razorpay secrets; `.env` git-ignored; `RAZORPAY_*` placeholders only. |
| **Definition of Done** | `./mvnw test` passes against Testcontainers PostgreSQL 16; Flyway `V1` applies cleanly; app boots cleanly on dev profile. |
| **Explicit Exclusions** | No auth/RBAC (`IMP-1.2`), no menu/QR (`IMP-1.3`/`1.4`), no orders (`IMP-1.5`), no Razorpay (`IMP-2.5`), no dataset import yet. |
| **Next Slice After `IMP-1.1`** | `IMP-1.2` — Spring Security, Staff RBAC (`StaffUser`), `AuditService`, and Restaurant Profile (`FR-001`, `FR-024`, `FR-026`). |

## 3. Synthetic Dataset Integration Protocol (`The Urban Fork`)
When `RESTOOS-DEMO-DATA/` is ready for implementation slices: (1) inspect manifest & validation report, (2) verify synthetic labelling, (3) map records to Flyway PostgreSQL schema, (4) keep invalid/edge-case QA fixtures separate for automated tests, (5) do not auto-import or treat fictional restaurant data as product requirements.
