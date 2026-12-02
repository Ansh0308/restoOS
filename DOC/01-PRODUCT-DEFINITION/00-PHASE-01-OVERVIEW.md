# Phase 01 Overview — RestoOS Project Foundation and Product Definition

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Phase:** Phase 01 — Project Foundation and Product Definition  
**Last Updated:** 2026-12-02  

---

## 1. Phase Purpose

Phase 01 establishes a single, reconciled, technology-aligned product definition for **RestoOS** before any system architecture, PostgreSQL schema design, API contract, visual UI design, or Java application code is produced. It reconciles the existing project documents in `DOC/` with the project owner's approved product and technology decisions (`DEC-001`–`DEC-017`).

## 2. Project Identity

| Attribute | Value | Status |
|---|---|---|
| **Product Name** | RestoOS | `CONFIRMED` |
| **Tagline** | The Operating System for Modern Restaurants | `CONFIRMED` |
| **Academic Project Title** | RestoOS — Integrated Restaurant ERP and QR-Based Ordering System | `CONFIRMED` |
| **Industry / Category** | Restaurant and Hospitality Technology / Restaurant ERP & Real-Time Ordering | `CONFIRMED` |
| **Application Type** | Full-stack browser-based web application (no customer app install required) | `CONFIRMED` |
| **Deployment & Tenancy** | Single-restaurant instance per deployment (reusable codebase, isolated PostgreSQL DB) | `CONFIRMED` |
| **Default Currency / Timezone / Language** | INR (`₹`), `Asia/Kolkata`, English (configurable; Gujarati/Hindi later) | `CONFIRMED` |
| **Payment Gateway** | Razorpay (via provider-agnostic Java interface + mock for tests) | `CONFIRMED` |
| **Academic Context** | Object-Oriented Analysis and Design (OOAD) | `CONFIRMED` |
| **Brand Visual Identity** | Name & tagline confirmed; logo, colour palette, typography, and design system not yet approved | `TO CONFIRM` |
| **Real Pilot Restaurant** | Not confirmed (use clearly labelled fictional data for dev/demo) | `CONFIRMED` |

## 3. Source Documents Reviewed

No prior Phase 00 discovery folder (`DOC/00-CONTEXT/`, `DOC/00-discovery/`, or `docs/00-discovery/`) existed. Discovery and reconciliation were performed directly from the nine files in `DOC/` (three core documents in `.md`, `.docx`, and `.pdf` formats). See [15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md](./15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md).

1. `DOC/Restaurant_ERP_Problem_Statement_and_Solution.md` (v1.0, 24 Nov 2026)
2. `DOC/Restaurant_ERP_SRS.md` (references `UML_DFD_Diagrams.pdf`, which is absent from `DOC/`, though its 12 figures are embedded in the SRS and transcribed in `.md`)
3. `DOC/Restaurant_ERP_OOAD_Report.md`

## 4. Scope of Phase 01

**In Scope:**
- Source audit, conflict resolution, and technology/product reconciliation.
- Complete product definition, MVP vs. ERP expansion boundaries, personas, user stories, use cases, RBAC matrix, sitemaps, user flows, low-fidelity wireframes, business rules, 5-state order lifecycle, NFRs, security requirements, content/brand requirements, traceability matrix, OOAD audit, decision/risk registers, and roadmap.

**Strictly Out of Scope (Not Performed):**
- Application scaffolding, Java code, Thymeleaf templates, Maven dependencies, Docker containers, PostgreSQL schemas/migrations, Razorpay API calls/keys, API contracts, polished UI design, or Git commits/pushes.

## 5. Confirmed Constraints & Approved Baseline

- **Language & Architecture:** Java 21 LTS, Spring Boot Modular Monolith, Spring MVC, Spring Security, Thymeleaf, Bootstrap 5, HTML/CSS/JS, Chart.js (`CONFIRMED` working baseline).
- **Persistence & Infra:** PostgreSQL (`DEC-002`, supersedes MySQL 8 in SRS), Spring Data JPA / Hibernate, Flyway, Docker & Docker Compose (`CONFIRMED`).
- **Real-Time, QR & Testing:** WebSocket/STOMP (with reconnect + server-state recovery), ZXing, Maven, OpenAPI, JUnit, Mockito, Testcontainers (`CONFIRMED` working baseline).
- **Payment:** Razorpay via Java gateway abstraction + mock implementation (`CONFIRMED`).

## 6. Current Readiness Classification

**Readiness: `GREEN` (for Phase 01 Product Definition → Phase 02 Architecture)**

All 10 owner questions (`Q-001`–`Q-010`) have been answered and recorded (`DEC-008`–`DEC-017`). Remaining items (e.g., Razorpay account dynamic QR capability verification, Phase 02 session-recovery mechanism design, and pre-commercial legal/GST confirmation) are Phase 02 architecture or pre-production deployment tasks, not Phase 01 product-definition blockers.

## 7. Document Index (`DOC/01-PRODUCT-DEFINITION/`)

| # | File | Purpose |
|---|---|---|
| 00 | [00-PHASE-01-OVERVIEW.md](./00-PHASE-01-OVERVIEW.md) | Phase purpose, identity, sources, readiness, and index |
| 01 | [01-PROJECT-CONTEXT.md](./01-PROJECT-CONTEXT.md) | Primary long-term AI IDE project context |
| 02 | [02-PRODUCT-REQUIREMENTS-DOCUMENT.md](./02-PRODUCT-REQUIREMENTS-DOCUMENT.md) | Comprehensive PRD (`FR-001`–`FR-040` + `SUP-*`) |
| 03 | [03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md](./03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md) | MVP boundary, MoSCoW + P0/P1/P2 priorities, ERP expansion |
| 04 | [04-PERSONAS-AND-USER-NEEDS.md](./04-PERSONAS-AND-USER-NEEDS.md) | Role-based personas, goals, pain points, and restrictions |
| 05 | [05-USER-STORIES-AND-ACCEPTANCE-CRITERIA.md](./05-USER-STORIES-AND-ACCEPTANCE-CRITERIA.md) | User stories (`US-*`) with Given/When/Then criteria |
| 06 | [06-USE-CASES-AND-ROLE-PERMISSION-MATRIX.md](./06-USE-CASES-AND-ROLE-PERMISSION-MATRIX.md) | Structured use cases (`UC-*`) and least-privilege RBAC matrix |
| 07 | [07-SITEMAP-AND-NAVIGATION.md](./07-SITEMAP-AND-NAVIGATION.md) | Navigation structures for Customer, Kitchen, Waiter, Owner, ERP |
| 08 | [08-USER-FLOWS.md](./08-USER-FLOWS.md) | End-to-end user journeys, Mermaid flows, and exception paths |
| 09 | [09-LOW-FIDELITY-WIREFRAMES.md](./09-LOW-FIDELITY-WIREFRAMES.md) | Technology-neutral low-fidelity screen layouts (`SCR-*`) |
| 10 | [10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md](./10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md) | Domain rules (`BR-*`) and 5-state order + independent lifecycles |
| 11 | [11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md](./11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md) | Testable NFRs (`NFR-*`), security, Razorpay & session isolation |
| 12 | [12-CONTENT-AND-BRAND-REQUIREMENTS.md](./12-CONTENT-AND-BRAND-REQUIREMENTS.md) | Brand, menu content, operational wording, and owner assets |
| 13 | [13-REQUIREMENTS-TRACEABILITY-MATRIX.md](./13-REQUIREMENTS-TRACEABILITY-MATRIX.md) | End-to-end traceability (`FR-001`–`FR-040`, `SUP-*`, `NFR-*`) |
| 14 | [14-OOAD-AND-DIAGRAM-REVIEW.md](./14-OOAD-AND-DIAGRAM-REVIEW.md) | Audit of UML/DFD diagrams, conceptual objects, and gaps |
| 15 | [15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md](./15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md) | Source inventory, MySQL→PostgreSQL impact, and conflicts |
| 16 | [16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md](./16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md) | Register of `DEC-*`, `Q-*`, `ASM-*`, `RISK-*`, `CON-*` |
| 17 | [17-IMPLEMENTATION-ROADMAP.md](./17-IMPLEMENTATION-ROADMAP.md) | Preserved 3-phase SRS roadmap and exit conditions |
| 18 | [18-PHASE-01-APPROVAL-CHECKLIST.md](./18-PHASE-01-APPROVAL-CHECKLIST.md) | Completeness, audit, and owner review checklist |
| 19 | [19-PROGRESS-AND-HANDOFF.md](./19-PROGRESS-AND-HANDOFF.md) | Cross-IDE continuity, work log, blockers, and next step |
