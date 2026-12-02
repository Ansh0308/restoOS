# RestoOS — Persistent Project Context Index

**Product:** RestoOS — *The Operating System for Modern Restaurants*  
**Academic Title:** RestoOS — Integrated Restaurant ERP and QR-Based Ordering System  
**Last Updated:** 2026-12-02  
**Current Stage:** Phase 03 — UI/UX Design, Branding & Design System (`DRAFT` — `REVIEW REQUIRED` — `NOT COMMITTED`)  
**Implementation Status:** `NOT STARTED` (no Java/Spring Boot code, DB schemas, or Docker configs created)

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
| **Phase 03 Design System (Under Review)** | [00-PHASE-03-OVERVIEW.md](./03-DESIGN-SYSTEM/00-PHASE-03-OVERVIEW.md) | Visual identity, JSON tokens, components, screens & SVG prototypes |
| **Architecture Decision Records** | [24-ARCHITECTURE-DECISION-RECORDS.md](./02-TECHNICAL-ARCHITECTURE/24-ARCHITECTURE-DECISION-RECORDS.md) | `ADR-001`+ technical decisions & trade-offs |
| **Architecture Traceability** | [22-ARCHITECTURE-TRACEABILITY-MATRIX.md](./02-TECHNICAL-ARCHITECTURE/22-ARCHITECTURE-TRACEABILITY-MATRIX.md) | `FR` → `Domain` → `Module` → `DB` → `API` → `Diagram` → `Test` |
| **Implementation Roadmap** | [23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md](./02-TECHNICAL-ARCHITECTURE/23-IMPLEMENTATION-ROADMAP-AND-DEPENDENCIES.md) | `IMP-1.x`, `IMP-2.x`, `IMP-3.x` engineering slices |
| **Latest Progress & Handoff** | [27-PROGRESS-AND-HANDOFF.md](./02-TECHNICAL-ARCHITECTURE/27-PROGRESS-AND-HANDOFF.md) | Current status, blockers, and exact next step |
| **Original Academic Sources** | `DOC/Restaurant_ERP_*` | Preserved untouched historical baselines |

---

## Current & Next Tasks

- **Current Task:** Phase 03 Design Pack finalised (`Concept A` & `Dark KDS` approved; `Logo Concept 1` provisional pending owner visual inspection).
- **Next Recommended Task:** After final logo & Phase 03 sign-off + commit, begin **Implementation Phase 1 — Slice `IMP-1.1`** (verify JDK 21 PATH, Maven Wrapper + Spring Boot 3.5.x scaffold, Docker Compose PostgreSQL 16, Flyway `V1` baseline).
- **Synthetic Demo Dataset:** `The Urban Fork — Modern Indian & Continental Kitchen` (`RESTOOS-DEMO-DATA/`, generated separately—adapt during `IMP-1.x`+, preserve invalid QA fixtures).
- **Preserved Pending Dependencies:** JDK 21 PATH verification (`IMP-1.1`), deferred PlantUML/Mermaid CLI rendering & missing `UML_DFD_Diagrams.pdf`, Razorpay QR Codes API check (`IMP-2.5`), pre-commercial legal/GST/retention policies (`Q-PRE-01`).

