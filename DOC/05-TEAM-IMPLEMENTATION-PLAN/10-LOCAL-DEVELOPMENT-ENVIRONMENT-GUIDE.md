# Local Development Environment Guide — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Prerequisites for Every Developer (Ansh, Bhavin, Trith)
- **Java 21 LTS** (`JAVA_HOME` pointing to JDK 21 and `%JAVA_HOME%\bin` first on `PATH`)
- **Docker & Docker Compose** (running daemon for PostgreSQL 16 & Testcontainers)
- **Git**, **Maven Wrapper (`./mvnw` / `mvnw.cmd`)**, and **Antigravity IDE** (with Phase 04 global + `.agents/skills/` loaded)

## 2. Independent Local Isolation Rules
- Each developer runs their **own local clone** and **own Docker Compose PostgreSQL 16 container** (never share one DB across developers).
- **Avoid Port / Container Collisions:** Use distinct `COMPOSE_PROJECT_NAME` (e.g., `restoos_ansh`), configurable `DB_PORT` (default `5432`, override via `.env`), and `SERVER_PORT` (`8080`) if multiple instances ever run on one machine.
- **Secrets:** Store local test env vars (`DB_PASSWORD`, `JOIN_CODE_PEPPER`, `RAZORPAY_*`) in git-ignored `.env` only. Only Trith/Razorpay tester needs Razorpay test-mode keys during `T-05.1`; all other dev/CI runs use `MockPaymentGateway`.

