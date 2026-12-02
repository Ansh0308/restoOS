# Technology Context and Source Reconciliation

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions)*  
**Last Updated:** 2026-12-02  

---

## 1. Source Document Inventory

No prior `DOC/00-CONTEXT/`, `DOC/00-discovery/`, or `docs/00-discovery/` folder existed. All nine files in `DOC/` were inspected.

| # | File Name | Relative Path | Type | Version / Date | Purpose | Relevant Requirements | Known Limitations | Authority & Status |
|---|---|---|---|---|---|---|---|---|
| 1 | `Restaurant_ERP_Problem_Statement_and_Solution.md` (+ `.docx`/`.pdf`) | `DOC/Restaurant_ERP_Problem_Statement_and_Solution.*` | Markdown / Word / PDF | v1.0 / 24 Nov 2026 | Business problem, vision, scope, roles, workflows, `FR-001`–`FR-040`, business rules, NFRs, 10-stage roadmap | `FR-001`–`FR-040`, rules, NFRs | Proposes Node/TypeScript; includes `OUT_FOR_DELIVERY`/`COMPLETED`/`ON_HOLD`; 10-stage roadmap | `DOCUMENTED` — Superseded where owner decisions apply |
| 2 | `Restaurant_ERP_SRS.md` (+ `.docx`/`.pdf`) | `DOC/Restaurant_ERP_SRS.*` | Markdown / Word / PDF | Undated | Formal SRS, `FR-001`–`FR-040`, 3-phase roadmap, Java/Spring Boot/MySQL stack, 12 UML/DFD figures | `FR-001`–`FR-040`, NFRs, 3-phase plan, DFD 0/1, 10 UML diagrams | References MySQL 8; includes `OUT_FOR_DELIVERY`/`COMPLETED`/`ON_HOLD`; cites missing `UML_DFD_Diagrams.pdf` | `DOCUMENTED` — Requires future revision for PostgreSQL & owner decisions |
| 3 | `Restaurant_ERP_OOAD_Report.md` (+ `.docx`/`.pdf`) | `DOC/Restaurant_ERP_OOAD_Report.*` | Markdown / Word / PDF | Undated (blank cover) | Academic OOAD Case Study Report with 10 UML diagrams | Conceptual classes, lifecycles, sequence/activity/component/deployment/package models | Omits DFD 0 & 1; Diagram 9 shows `Node.js 22 LTS`; Diagram 5 shows `$46.20`; Diagram 7 shows `OUT_FOR_DELIVERY`/`COMPLETED` | `DOCUMENTED` — Academic conceptual artifact; requires Phase 02 alignment |

**Missing Referenced Material:** `UML_DFD_Diagrams.pdf` (cited in SRS §8) is absent from `DOC/`, though its 12 figures are embedded in `Restaurant_ERP_SRS.docx`/`.pdf` and transcribed as picture text in `Restaurant_ERP_SRS.md`.

---

## 2. Approved Working Technology Baseline

| Layer | Technology | Status |
|---|---|---|
| **Language** | Java 21 LTS (mandatory for OOAD) | `CONFIRMED` |
| **Architecture** | Modular Monolith | `CONFIRMED` |
| **Backend & Security** | Spring Boot, Spring MVC, Spring Security | `CONFIRMED` |
| **Presentation** | Thymeleaf, HTML, CSS, Bootstrap 5, JavaScript, Chart.js | `CONFIRMED` |
| **Database & Migrations** | PostgreSQL (supersedes MySQL 8), Spring Data JPA / Hibernate, Flyway | `CONFIRMED` |
| **Real-Time & QR** | WebSocket / STOMP (with reconnect + server-state recovery), ZXing | `CONFIRMED` |
| **Payment** | Razorpay (via Java gateway interface + mock implementation) | `CONFIRMED` |
| **Build, Docs, Testing, Infra** | Maven, OpenAPI, JUnit, Mockito, Testcontainers, Docker & Docker Compose | `CONFIRMED` |

*Constraint:* Do not introduce React, Angular, or Vue without an approved architectural reason. Exact dependency versions will be evaluated in Phase 02.

---

## 3. Required Future Revisions to Original SRS & OOAD Artifacts

Original files in `DOC/` are **not** modified in Phase 01. When updated in Phase 02+:
1. **MySQL → PostgreSQL:** Update SRS §2.3, §3.2, §6.3, §7, §8.11 (Figure 11), §9 (Phase 1 exit), and §10 (integration tests) from MySQL 8 to PostgreSQL + Testcontainers.
2. **Node.js → Java 21 / Spring Boot:** Update OOAD Report Diagram 9 (Deployment) from `Node.js 22 LTS` to `Java 21 / Spring Boot`.
3. **Currency `$46.20` → `INR (₹)`:** Update OOAD Report Diagram 5 (QR Payment Sequence) from `$46.20` to INR.
4. **Order Lifecycle (5 States):** Update SRS §6.2, Fig 6, Fig 9 and OOAD Report Diagrams 4, 6, 7 to remove `OUT_FOR_DELIVERY` and `COMPLETED` from the normal order lifecycle and model `ON_HOLD` as an exception/issue flag.
5. **Tenancy, Session, Waiter & Razorpay:** Update SRS §2.2 (remove `Platform administrator` from MVP), §4 (`FR-030` scope adjustment), and §3.2 (Razorpay selected via abstraction).

---

## 4. Document Contradictions & Conflicts Reconciled

| ID | Topic | Conflicting Sources | Resolution Applied |
|---|---|---|---|
| `CON-001` | **Backend Language** | Problem Statement (§13.3) & OOAD Diag 9 (`Node.js`) vs. SRS (`Java 21`). | **Resolved (`DEC-001`):** Java 21 LTS + Spring Boot. |
| `CON-002` | **Database** | SRS (`MySQL 8`) vs. Problem Statement & OOAD Diags 8–9 (`PostgreSQL`). | **Resolved (`DEC-002`):** PostgreSQL. |
| `CON-003` | **Currency** | Owner (`INR`) vs. OOAD Diag 5 (`$46.20`). | **Resolved (`DEC-011`):** INR (`₹`) default. |
| `CON-004` | **Order Lifecycle & Closure** | SRS/PS (`OUT_FOR_DELIVERY`, `COMPLETED`, `ON_HOLD`) & OOAD Diag 7 (`SERVED` + `PAID` -> `COMPLETED`) vs. Owner Decision (`Q-005`). | **Resolved (`DEC-012`):** 5-state lifecycle `PLACED → ACCEPTED → PREPARING → READY → SERVED`; `SERVED` is terminal order state; session closes only after orders resolved + bill settled. |
| `CON-005` | **Roadmap Granularity** | Problem Statement (10 stages) vs. SRS (3 phases). | **Resolved:** SRS 3-phase roadmap retained as primary. |
| `CON-006` | **UML Coverage Gaps** | SRS/OOAD diagrams omit waiter-call sequence, cancellation/refund sequence, and item-level states. | **Documented:** Audited in [14-OOAD-AND-DIAGRAM-REVIEW.md](./14-OOAD-AND-DIAGRAM-REVIEW.md) for Phase 02 diagram updates. |
| `CON-007` | **Deployment Tenancy** | Problem Statement (§13.4 single-restaurant) vs. §5 (`Platform administrator`) & `FR-037`. | **Resolved (`DEC-008`):** Single-restaurant instance per deployment; multi-tenant/multi-branch excluded from MVP. |
| `CON-008` | **Waiter Assignment (`FR-030`)** | `FR-030` specifies waiter table assignments vs. Owner Decision (`Q-008`). | **Resolved (`DEC-015`):** Generalised waiter dashboard in MVP; `FR-030` preserved with recorded scope adjustment. |
