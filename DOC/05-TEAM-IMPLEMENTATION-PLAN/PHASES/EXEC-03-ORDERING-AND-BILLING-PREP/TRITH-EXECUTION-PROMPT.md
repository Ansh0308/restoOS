# AI IDE Execution Prompt — Trith (`EXEC-03` / `T-03.3`)

- **Role:** Senior Java Billing & Financial Engineer. **Developer:** Trith | **Task:** `T-03.3` (5 pts) | **Branch:** `feat/trith/t-03-3-billing-core`.
- **Context:** Read `AGENTS.md`, `TRITH-TODO.md`, `14-BILLING-AND-RAZORPAY-ARCHITECTURE.md` §3–4, `07-DATABASE-DATA-DICTIONARY.md` (`bills`, `bill_lines`), `CUS-08`, `OWN-11`, `12`, `20`.
- **Scope:** `V7__bills_and_bill_lines.sql`, `com.restoos.billing` (`BigDecimal` combined bill calculator, configurable tax/discount/service-charge/rounding, `bill_version` lock, `SETTLED_ZERO` for zero-value cancelled sessions, no split/partial bills), `CUS-08`, `OWN-11` basic order view, `OWN-12`, `OWN-20` browser-printable `@media print` receipt.
- **Exclusions:** No hardcoded GST rate; no Razorpay live calls yet (`T-05.1`).
- **Skills:** `java-springboot`, `test-driven-development`, `restoos-razorpay-integration`, `restoos-database-migrations`, `restoos-testing`.
- **Tests & Done:** `TST-BIL-001`, `TST-BIL-002` (using `FakeBillingOrderReader` + real `Order` snapshots). Update `PROGRESS/TRITH-PROGRESS.md`. PR for Bhavin. **Stop after `T-03.3`.**

