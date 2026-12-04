# RestoOS — Persistent Project Context Index

**Product:** RestoOS — *The Operating System for Modern Restaurants*  
**Academic Title:** RestoOS — Integrated Restaurant ERP and QR-Based Ordering System  
**Last Updated:** 2026-12-04  
**Current Stage:** Phase 06 (`EXEC-06` / `GATE-06-ERP-RELEASE`) Complete (`V1`–`V12` Merged & Verified on `main`)  
**Implementation Status:** `COMPLETE (MVP + Phase 3 ERP)` (`75/75` automated tests passing via `.\mvnw.cmd -o clean test` against Testcontainers PostgreSQL 16)

---

## Mandatory Entry Point for Future AI IDE Sessions

1. Read [AGENTS.md](../AGENTS.md) at the repository root.
2. Inspect `git status` and `git log -n 5 --oneline`.
3. Read the authoritative documents linked below before proposing or writing any code.

---

## Authoritative Documentation Map

| Area | Document | Purpose |
|---|---|---|
| **Long-Term Context** | [01-PROJECT-CONTEXT.md](./01-PRODUCT-DEFINITION/01-PROJECT-CONTEXT.md) | Vision, roles, modules, confirmed rules & stack |
| **Phase 01 Foundation (Approved)** | [00-PHASE-01-OVERVIEW.md](./01-PRODUCT-DEFINITION/00-PHASE-01-OVERVIEW.md) | Phase 01 scope, readiness, index |
| **PRD (`FR-001`–`FR-040` + `SUP-*`)** | [02-PRODUCT-REQUIREMENTS-DOCUMENT.md](./01-PRODUCT-DEFINITION/02-PRODUCT-REQUIREMENTS-DOCUMENT.md) | Functional requirements & owner adjustments |
| **MVP Scope & Priorities** | [03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md](./01-PRODUCT-DEFINITION/03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md) | Dine-in MVP vs. Phase 3 ERP vs. deferred/excluded |
| **Business Rules & Lifecycles** | [10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md](./01-PRODUCT-DEFINITION/10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md) | 5-state order lifecycle, session, billing, Razorpay rules |
| **Decisions & Risks (Phase 01)** | [16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md](./01-PRODUCT-DEFINITION/16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md) | `DEC-001`–`DEC-017`, `ASM-*`, `RISK-*`, `CON-*` |
| **Phase 01 Approval & Handoff** | [18-PHASE-01-APPROVAL-CHECKLIST.md](./01-PRODUCT-DEFINITION/18-PHASE-01-APPROVAL-CHECKLIST.md) | Approved Phase 01 gate |
| **Phase 02 Architecture (Approved)** | [00-PHASE-02-OVERVIEW.md](./02-TECHNICAL-ARCHITECTURE/00-PHASE-02-OVERVIEW.md) | Complete technical architecture, DB, API, OOAD & UML index |
| **Phase 03 Design System** | [00-PHASE-03-OVERVIEW.md](./03-DESIGN-SYSTEM/00-PHASE-03-OVERVIEW.md) | Visual identity, JSON tokens, components, screens & SVG prototypes |
| **Phase 04 Engineering Env (Under Review)** | [00-PHASE-04-OVERVIEW.md](./04-ENGINEERING-ENVIRONMENT/00-PHASE-04-OVERVIEW.md) | Global/local skill registers, activation matrix, workflow & quality gates |
| **Project-Local Skills** | [09-PROJECT-LOCAL-SKILL-INDEX.md](./04-ENGINEERING-ENVIRONMENT/09-PROJECT-LOCAL-SKILL-INDEX.md) | 10 RestoOS skills in `.agents/skills/` |
| **Phase 05 Team Roadmap (Under Review)** | [00-PHASE-05-OVERVIEW.md](./05-TEAM-IMPLEMENTATION-PLAN/00-PHASE-05-OVERVIEW.md) | 6-phase parallel roadmap for Ansh, Bhavin & Trith |
| **Master Execution Plan & Prompts** | [03-MASTER-IMPLEMENTATION-ROADMAP.md](./05-TEAM-IMPLEMENTATION-PLAN/03-MASTER-IMPLEMENTATION-ROADMAP.md) · [Prompt Index](./05-TEAM-IMPLEMENTATION-PLAN/18-EXECUTION-PROMPT-INDEX.md) | Dependency graph, `TASK-REGISTER.json`, `EXEC-01`–`06` |
| **Team TODOs & Progress Logs** | [Ansh TODO](./05-TEAM-IMPLEMENTATION-PLAN/TEAM/ANSH-TODO.md) · [Bhavin TODO](./05-TEAM-IMPLEMENTATION-PLAN/TEAM/BHAVIN-TODO.md) · [Trith TODO](./05-TEAM-IMPLEMENTATION-PLAN/TEAM/TRITH-TODO.md) · [Integration Log](./05-TEAM-IMPLEMENTATION-PLAN/PROGRESS/INTEGRATION-PROGRESS.md) | Individual task checklists & per-developer progress tracking |
| **Architecture Decision Records** | [24-ARCHITECTURE-DECISION-RECORDS.md](./02-TECHNICAL-ARCHITECTURE/24-ARCHITECTURE-DECISION-RECORDS.md) | `ADR-001`+ technical decisions & trade-offs |
| **Architecture Traceability** | [22-ARCHITECTURE-TRACEABILITY-MATRIX.md](./02-TECHNICAL-ARCHITECTURE/22-ARCHITECTURE-TRACEABILITY-MATRIX.md) | `FR` → `Domain` → `Module` → `DB` → `API` → `Diagram` → `Test` |
| **Implementation Roadmap** | [23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md](./02-TECHNICAL-ARCHITECTURE/23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md) | `IMP-1.x`, `IMP-2.x`, `IMP-3.x` engineering slices |
| **Latest Progress & Handoff** | [27-PROGRESS-AND-HANDOFF.md](./02-TECHNICAL-ARCHITECTURE/27-PROGRESS-AND-HANDOFF.md) | Current status, blockers, and exact next step |
| **Original Academic Sources** | `DOC/Restaurant_ERP_*` | Preserved untouched historical baselines |

---

## Current & Next Tasks

- **Current Task:** `EXEC-06` (`T-06.1` Inventory/Recipes `V10`, `T-06.2` Purchasing/Wastage `V11`, and `T-06.3` Expenses/Cash/Shifts/Hardening `V12`) merged and verified at `GATE-06-ERP-RELEASE` (`75/75` PASS).
- **Next Recommended Task:** Pre-commercial legal/GST/retention confirmation (`Q-PRE-01`) and pilot staging deployment (`compose.yaml` + `scripts/db/{backup,restore}-postgres.ps1`).
- **Synthetic Demo Dataset:** `The Urban Fork — Modern Indian & Continental Kitchen` (`RESTOOS-DEMO-DATA/`, seeded via `@Profile("dev")` `DevDemoDataSeeder`).
- **Preserved Pending Dependencies:** Pre-commercial legal/GST/retention policies (`Q-PRE-01`), live Razorpay production credentials & webhook TLS endpoint configuration (`prod`).

