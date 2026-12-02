<div align="center">

# RestoOS

### *The Operating System for Modern Restaurants*

**RestoOS — Integrated Restaurant ERP and QR-Based Ordering System**

[![Stage](https://img.shields.io/badge/Stage-Phase%2001%20Complete%20(Product%20Definition)-2ea44f?style=for-the-badge)](./DOC/01-PRODUCT-DEFINITION/00-PHASE-01-OVERVIEW.md)
[![Java](https://img.shields.io/badge/Java-21%20LTS-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](./DOC/01-PRODUCT-DEFINITION/15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-Modular%20Monolith-6DB33F?style=for-the-badge&logo=springboot&logoColor=white)](./DOC/01-PRODUCT-DEFINITION/15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Relational%20DB-316192?style=for-the-badge&logo=postgresql&logoColor=white)](./DOC/01-PRODUCT-DEFINITION/15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md)
[![Docker](https://img.shields.io/badge/Docker-Local%20Infra-2496ED?style=for-the-badge&logo=docker&logoColor=white)](./DOC/01-PRODUCT-DEFINITION/15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md)
[![Razorpay](https://img.shields.io/badge/Payments-Razorpay-02042B?style=for-the-badge&logo=razorpay&logoColor=white)](./DOC/01-PRODUCT-DEFINITION/11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md)

</div>

---

## Overview

**RestoOS** is a browser-based, role-driven, real-time restaurant operations platform and Enterprise Resource Planning (ERP) system designed for modern dine-in restaurants.

Traditional restaurants often rely on printed menus, verbal order handoffs, paper tickets, and disconnected billing counters—leading to misheard orders, wrong-table deliveries, slow service, and unverified payment reconciliation. **RestoOS** unifies **customers, kitchen staff, waiters, cashiers, managers, and owners** around one PostgreSQL-backed transactional source of truth.

> **Current Project Status:** **Phase 01 (Project Foundation & Product Definition)** is drafted and audited. No application code, database schemas, or Docker configurations have been scaffolded yet—awaiting final sign-off to begin **Phase 02 (System Architecture & Detailed OOAD Design)**.

---

## Core Dine-In Experience

```mermaid
flowchart LR
    A[Staff Opens Table Session] --> B[1 Customer Scans Table QR]
    B --> C[Browse INR Menu & Submit Order]
    C --> D[PLACED]
    D --> E[Kitchen Accepts: ACCEPTED]
    E --> F[PREPARING & Item Readiness]
    F --> G[READY]
    G --> H[Any Waiter Delivers: SERVED]
    H --> I[Combined Bill + Razorpay / Cash]
    I --> J[Verified PAID & Staff Closes Session]
```

### Key Product Principles
- **Single-Restaurant Instance Per Deployment:** One reusable codebase deployed independently per restaurant with isolated configuration and its own PostgreSQL database.
- **One Ordering Customer Per Table:** Staff open a `TableSession` when guests are seated. One customer scans the table QR in their mobile browser (no app install or registration required) and orders for the table. Second-device auto-takeover is blocked.
- **5-State Order Lifecycle + Item-Level Prep:** `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` (with `REJECTED` and `CANCELLED` as exceptional outcomes, plus item-level readiness tracking).
- **Generalised Waiter Dashboard:** All authenticated waiters share one floor dashboard showing all tables, ready items, and waiter calls—with individual action attribution and concurrency protection.
- **Verified Billing & Razorpay Integration:** One combined table bill in `INR (₹)` using `BigDecimal` / `NUMERIC`, configurable tax/discount/service-charge/rounding policies, server-side Razorpay signature/webhook verification, and audited manual cash recording.

---

## User Roles & Interfaces

| Role | Interface | Primary Responsibilities |
|---|---|---|
| **Customer** | Mobile Browser (Guest) | Scan table QR, join staff-opened session, browse menu, submit orders, cancel pre-acceptance (`PLACED`), track live 5-state status, call waiter, pay combined bill via Razorpay |
| **Kitchen Staff** | Kitchen Display System (KDS) | View incoming queue, explicitly accept/reject orders, track preparation & item-level readiness, flag prep issues |
| **Waiter** | Generalised Floor Dashboard | View all tables, deliver `READY` food (`SERVED`), acknowledge & resolve waiter calls |
| **Manager** | Operations Portal | Open/close sessions, authorise session recovery, handle post-acceptance cancellations/refunds, view operational reports |
| **Owner** | Admin & Analytics Portal | Configure restaurant profile, menu, tables/QR, staff roles, tax/Razorpay settings, live KPIs, and analytics |
| **Cashier** *(Optional)* | Counter POS Browser | View combined bills, record full cash/terminal payments, verify pending Razorpay attempts, print browser receipts |

---

## Technology Baseline

| Layer | Technology |
|---|---|
| **Language & Architecture** | Java 21 LTS · Spring Boot (Modular Monolith) |
| **Web & Security** | Spring MVC · Spring Security |
| **Frontend** | Thymeleaf · HTML5 · CSS3 · Bootstrap 5 · JavaScript · Chart.js |
| **Database & Migrations** | PostgreSQL · Spring Data JPA / Hibernate · Flyway |
| **Real-Time & QR** | WebSocket / STOMP (with reconnect & state recovery) · ZXing |
| **Payments** | Razorpay (via provider-agnostic Java interface + mock for tests) |
| **Build, Docs & Testing** | Maven · OpenAPI · JUnit · Mockito · Testcontainers |
| **Infrastructure** | Docker & Docker Compose |

---

## Implementation Roadmap

| Phase | Focus | Exit Condition |
|---|---|---|
| **Phase 1 — Foundation & QR Ordering** | Auth/RBAC, restaurant setup, menu, tables, ZXing QRs, staff-opened single-customer sessions, cart, idempotent orders, PostgreSQL snapshots | Customer scans QR, browses menu, and submits a valid order persisted in PostgreSQL |
| **Phase 2 — Live Operations & Razorpay** | WebSocket/STOMP live updates, KDS (5-state + item-level), generalised waiter dashboard, waiter calls, combined billing, Razorpay verification, manual cash, analytics, audit logs | End-to-end dine-in ordering, service, and verified payment lifecycle passes acceptance tests |
| **Phase 3 — ERP Expansion & Hardening** | Ingredient inventory, versioned recipes/BOM, vendors & purchase orders, wastage, estimated food cost, expenses, cash drawer, staff shifts, accounting exports, hardening | Stock and financial records reconcile; regression, security, and recovery tests pass |

---

## Documentation Structure

All project documentation lives in [`DOC/`](./DOC/):

- **Foundation Pack ([`DOC/01-PRODUCT-DEFINITION/`](./DOC/01-PRODUCT-DEFINITION/00-PHASE-01-OVERVIEW.md)):**
  - [Phase 01 Overview](./DOC/01-PRODUCT-DEFINITION/00-PHASE-01-OVERVIEW.md) · [Project Context](./DOC/01-PRODUCT-DEFINITION/01-PROJECT-CONTEXT.md) · [PRD (`FR-001`–`FR-040`)](./DOC/01-PRODUCT-DEFINITION/02-PRODUCT-REQUIREMENTS-DOCUMENT.md) · [MVP Scope](./DOC/01-PRODUCT-DEFINITION/03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md)
  - [Personas](./DOC/01-PRODUCT-DEFINITION/04-PERSONAS-AND-USER-NEEDS.md) · [User Stories & AC](./DOC/01-PRODUCT-DEFINITION/05-USER-STORIES-AND-ACCEPTANCE-CRITERIA.md) · [Use Cases & RBAC](./DOC/01-PRODUCT-DEFINITION/06-USE-CASES-AND-ROLE-PERMISSION-MATRIX.md)
  - [Sitemap & Navigation](./DOC/01-PRODUCT-DEFINITION/07-SITEMAP-AND-NAVIGATION.md) · [User Flows](./DOC/01-PRODUCT-DEFINITION/08-USER-FLOWS.md) · [Low-Fidelity Wireframes](./DOC/01-PRODUCT-DEFINITION/09-LOW-FIDELITY-WIREFRAMES.md) · [Content & Brand](./DOC/01-PRODUCT-DEFINITION/12-CONTENT-AND-BRAND-REQUIREMENTS.md)
  - [Business Rules & Lifecycles](./DOC/01-PRODUCT-DEFINITION/10-BUSINESS-RULES-AND-STATE-LIFECYCLES.md) · [NFRs & Security](./DOC/01-PRODUCT-DEFINITION/11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md) · [Traceability Matrix](./DOC/01-PRODUCT-DEFINITION/13-REQUIREMENTS-TRACEABILITY-MATRIX.md)
  - [OOAD & Diagram Review](./DOC/01-PRODUCT-DEFINITION/14-OOAD-AND-DIAGRAM-REVIEW.md) · [Tech Reconciliation](./DOC/01-PRODUCT-DEFINITION/15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md) · [Decisions & Risks](./DOC/01-PRODUCT-DEFINITION/16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md)
  - [Implementation Roadmap](./DOC/01-PRODUCT-DEFINITION/17-IMPLEMENTATION-ROADMAP.md) · [Approval Checklist](./DOC/01-PRODUCT-DEFINITION/18-PHASE-01-APPROVAL-CHECKLIST.md) · [Progress & Handoff](./DOC/01-PRODUCT-DEFINITION/19-PROGRESS-AND-HANDOFF.md)
- **Original Source Artifacts (`DOC/`):**
  - [Problem Statement & Solution](./DOC/Restaurant_ERP_Problem_Statement_and_Solution.md) · [Software Requirements Specification (SRS)](./DOC/Restaurant_ERP_SRS.md) · [OOAD Case Study Report](./DOC/Restaurant_ERP_OOAD_Report.md)

---

## Security & Configuration Note

- **Secrets Policy:** Never commit Razorpay API keys, webhook secrets, or database credentials to Git. All sensitive configuration will be injected via environment variables during implementation.
- **Academic & Demo Data:** Development and demonstration setups use clearly labelled fictional restaurant data (`INR`, `Asia/Kolkata`, illustrative tax configs). Real GST, legal, and production payment settings must be confirmed prior to commercial deployment.

