# AI IDE Execution Prompt — Trith (`EXEC-02` / `T-02.1`)

- **Role:** Senior Java Security & Backend Engineer. **Developer:** Trith | **Task:** `T-02.1` (5 pts) | **Branch:** `feat/trith/t-02-1-identity-restaurant`.
- **Context:** Read `AGENTS.md`, `TRITH-TODO.md`, `06-USE-CASES-AND-ROLE-PERMISSION-MATRIX.md`, `07-DATABASE-DATA-DICTIONARY.md` (`staff_users`, `restaurant_profiles`), `17-SECURITY-ARCHITECTURE-AND-THREAT-MODEL.md`, `OWN-09`, `10`, `19`.
- **Scope:** `V2__identity_and_restaurant.sql`, `com.restoos.identity` (Spring Security form login, `BCryptPasswordEncoder`, `StaffUser`, RBAC roles `OWNER/MANAGER/KITCHEN_STAFF/WAITER/CASHIER`, `OWN-09`, `OWN-10`), `com.restoos.restaurant` (`RestaurantProfile`, `INR`, `Asia/Kolkata`, configurable tax/service-charge/rounding policy, `OWN-19`).
- **Exclusions:** Do not edit `V3`/`V4`, `dining/`, `menu/`, or `billing/`.
- **Skills:** `java-springboot`, `spring-security`, `restoos-security-review`, `restoos-database-migrations`, `restoos-testing`.
- **Tests & Done:** `TST-CFG-001`, `TST-SEC-001` (401/403 RBAC MockMvc + Testcontainers). Update `PROGRESS/TRITH-PROGRESS.md`. PR for Bhavin. **Stop after `T-02.1`.**

