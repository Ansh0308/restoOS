---
name: restoos-database-migrations
description: Protect PostgreSQL 16 schema integrity, Flyway migrations, NUMERIC money precision, and partial unique indexes in RestoOS.
---

# RestoOS Database Migrations

## When to Use
Activate when designing, creating, or testing Flyway migrations (`src/main/resources/db/migration/`) or JPA entity mappings.

## Mandatory Rules
- **Flyway Authority:** Flyway owns schema evolution (`flyway-core` + `flyway-database-postgresql`). Never use `spring.jpa.hibernate.ddl-auto=update` or `create` in dev/prod. Never edit already-applied migrations.
- **PostgreSQL 16 Standards:** Follow `DOC/02-TECHNICAL-ARCHITECTURE/06-POSTGRESQL-DATABASE-DESIGN.md` and `07-DATABASE-DATA-DICTIONARY.md`.
- **Critical Invariants:** Use `NUMERIC(12,2)` for money, `TIMESTAMPTZ` for timestamps, `BIGINT GENERATED ALWAYS AS IDENTITY` + `UUID` `public_id`s, `@Version` optimistic locking, and partial unique indexes (`uq_table_one_active_session`, `uq_session_one_active_customer`, `uq_active_claim_per_order_item`).
- **Dataset Boundary:** Keep `RESTOOS-DEMO-DATA/` out of Flyway production migrations.
- **Verification:** Verify migrations against real PostgreSQL 16 via Testcontainers (`PostgreSQLContainer`).

