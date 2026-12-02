# RestoOS — Agent & Engineering Continuity Rules

**Primary Context Entry Point:** [DOC/PROJECT_CONTEXT_INDEX.md](./DOC/PROJECT_CONTEXT_INDEX.md)

## Mandatory Session Protocol

1. **Inspect Repository & Git State:** Run `git status` and `git log -n 5 --oneline` before making changes.
2. **Read Context Index:** Open `DOC/PROJECT_CONTEXT_INDEX.md` and follow links to the active phase documents, decisions (`DEC-*`, `ADR-*`), and latest `PROGRESS-AND-HANDOFF.md`.
3. **Identify Actual Current Task:** Never assume a phase or slice is complete unless repository evidence (code + passing tests) proves it.
4. **Preserve Existing Work:** Do not overwrite or delete original `DOC/Restaurant_ERP_*` academic sources or approved foundation/architecture decisions without explicit owner approval.
5. **Respect Phase & Scope Boundaries:**
   - Single-restaurant instance per deployment (isolated PostgreSQL DB).
   - One active ordering customer per staff-opened `TableSession` (15-min single-use HMAC-SHA256 join code, no auto-takeover).
   - 5-state order lifecycle (`PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED`) + item-level readiness; no `OUT_FOR_DELIVERY` or `COMPLETED`.
   - Generalised waiter dashboard (no mandatory table assignments in MVP) with mandatory item-level `DeliveryClaim` + `DeliveryClaimItem` before serving.
   - Razorpay via Java `PaymentGateway` interface + Mock impl; env-var secrets only (never commit keys/secrets).
   - Java `BigDecimal` & PostgreSQL `NUMERIC` for all money; `INR` & `Asia/Kolkata` defaults.
6. **Maintain Continuity:** Update `PROGRESS-AND-HANDOFF.md`, decision registers, and traceability matrices after meaningful changes.
7. **Evidence-Based Reporting:** Only mark items `IMPLEMENTED` with actual code and `VERIFIED` with actual executed test output. Never invent completed work.
8. **Git Discipline:** Do not force-push, rewrite history, or commit unapproved phase packs.

