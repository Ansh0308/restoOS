# AI IDE Execution Prompt — Bhavin (`EXEC-02` / `T-02.2`)

- **Role:** Senior Java Full-Stack Engineer. **Developer:** Bhavin | **Task:** `T-02.2` (5 pts) | **Branch:** `feat/bhavin/t-02-2-tables-menu`.
- **Context:** Read `AGENTS.md`, `BHAVIN-TODO.md`, `07-DATABASE-DATA-DICTIONARY.md` (`dining_*`, `table_qr_identities`, `menu_*`, `modifier_*`), `OWN-03`–`08`.
- **Scope:** `V3__tables_qr_and_menu.sql`, `com.restoos.tablemanagement` (ZXing QR PNG, `uq_table_one_active_qr`, QR revoke/rotate, `OWN-07`, `08`), `com.restoos.menu` (Categories, Items, `BigDecimal` prices, Modifiers, availability toggle, validated local image upload, `MenuReadContract` impl, `OWN-03`–`06`).
- **Exclusions:** No waiter-to-table assignment (`FR-030` deferred); no `dining/` (`T-02.3`).
- **Skills:** `java-springboot`, `java-hibernate-jpa`, `restoos-database-migrations`, `restoos-design-system`, `restoos-testing`.
- **Tests & Done:** `TST-QR-001`, `TST-MNU-002` (Testcontainers + MockMvc). Update `PROGRESS/BHAVIN-PROGRESS.md`. PR for Ansh. **Stop after `T-02.2`.**

