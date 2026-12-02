# RestoOS — Project Context (Long-Term AI IDE Reference)

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions)*  
**Last Updated:** 2026-12-02  
**Primary Audience:** Project Owner, Engineers, and any AI IDE continuing work on RestoOS  

---

## 1. Project Vision

**RestoOS — The Operating System for Modern Restaurants** is an integrated, role-based, real-time restaurant Enterprise Resource Planning (ERP) and QR-based dine-in ordering web application. Its academic title is **RestoOS — Integrated Restaurant ERP and QR-Based Ordering System**.

RestoOS is **not** a static QR menu, a generic e-commerce storefront, or a third-party food-delivery marketplace. It is a single-restaurant-per-deployment operational platform connecting dine-in customers, kitchen staff, waiters, cashiers (optional), managers, and restaurant owners through one PostgreSQL-backed transactional source of truth.

## 2. Problem Statement

Traditional restaurants rely on printed menus, verbal order taking, handwritten tickets, manual kitchen coordination, physical billing, and disconnected spreadsheets. This causes misheard orders, missing modifiers, wrong-table deliveries, poor order visibility for customers, missed waiter calls, unverified payment reconciliation, and weak owner visibility into sales, bottlenecks, and ingredient costs.

## 3. Approved Product Model & Solution

- **Single-Restaurant Deployment (`Q-001`):** One reusable codebase deployed independently per restaurant with its own configuration and isolated PostgreSQL database (no multi-tenant SaaS or multi-branch in MVP).
- **One Ordering Customer Per Table (`Q-002`):** Authorised staff opens the `TableSession` when diners are seated. One customer per table scans the unique, non-guessable, revocable table QR in a mobile browser (no registration/app install), joins the active session, places one or more orders for the group, tracks live progress, calls a waiter, views one combined table bill, and initiates payment. A second device cannot automatically hijack an active session; staff-authorised session recovery will be designed in Phase 02.
- **Simplified 5-State Order Lifecycle (`Q-005`):** `PLACED` → `ACCEPTED` → `PREPARING` → `READY` → `SERVED` (with `REJECTED` and `CANCELLED` as exceptional outcomes; operational holds handled separately; no `OUT_FOR_DELIVERY` or `COMPLETED` states). Item-level preparation/readiness is retained in the MVP (`Q-007`).
- **Generalised Waiter Dashboard (`Q-008`):** No mandatory waiter-to-table assignment in MVP. Every authenticated waiter can view all tables, active orders, ready items, and service requests, and act on them with individual accountability and concurrency protection.
- **Razorpay + Manual Cash (`Q-003`, `Q-004`, `Q-006`):** Configurable INR (`₹`) / `Asia/Kolkata` billing (taxes, inclusive/exclusive pricing, discounts, service charges, rounding; split/partial bills deferred). Online payments use **Razorpay** via a Java payment gateway interface (with a mock implementation for tests) and strict server-side signature/webhook verification. Browser-based printable receipts suffice for MVP (`Q-009`).

## 4. User Roles

| Role | Primary Surface | Core Responsibility |
|---|---|---|
| **Customer** | Mobile Browser (no login) | Scan table QR, join staff-opened session, browse menu, manage cart, submit orders, cancel pre-acceptance, track status, call waiter, view combined bill, pay via Razorpay |
| **Kitchen Staff** | Kitchen Display / Tablet | View incoming queue, explicitly accept/reject orders, start prep, mark orders/items ready, report prep issues |
| **Waiter** | Mobile / Tablet Browser | Generalised dashboard across all tables: view table-grouped orders, deliver ready food, mark `SERVED`, acknowledge & resolve waiter calls |
| **Manager** | Desktop / Tablet Browser | Daily floor/kitchen/menu/staff operations, open/close sessions, post-acceptance cancellations, overrides within owner-delegated permissions |
| **Owner** | Desktop / Tablet Browser | Full restaurant administration, tax/Razorpay settings, overrides, live operations, financial & sales reports |
| **Cashier** *(Optional)* | Counter POS Browser | View bills, record cash/card terminal payments, process approved refunds, close bills/sessions |
| **Razorpay** *(External)* | HTTPS API / Webhooks | Create server-side payment orders/QR/links and send signed webhook confirmations |

## 5. Major Product Modules

- **Core MVP (Implementation Phases 1 & 2):** Restaurant Profile & Settings (`INR`, `Asia/Kolkata`, configurable taxes), Staff Auth & RBAC, Menu/Category/Modifier Management, Tables & QR Tokens, Staff-Opened Single-Customer Dining Sessions, Customer Browsing & Cart, Order Management & Snapshots, KDS (5-state + item-level readiness), Generalised Waiter Operations, Real-Time Notifications, Waiter Service Requests, Combined Table Billing (no split/partial), Razorpay Integration (via abstraction + mock) & Manual Cash Recording, Cancellations/Refunds, Owner Live Dashboard & Core Analytics, Browser-Printable Receipts, Audit Logging.
- **Later ERP Expansion (Implementation Phase 3):** Ingredient Inventory & Units, Recipe/BOM & Costing, Stock Reservations/Consumption/Wastage, Vendors & Purchase Orders, Goods Receiving, Expenses & Cash Drawer Management, Staff Shifts & Attendance, Accounting Exports.
- **Optional Future Scope:** Multi-branch, Loyalty/Promotions, Takeaway/Delivery, Split/Partial Bills, Thermal KOT/Bill Printers, Gujarati/Hindi localisation.
- **Excluded Scope:** Full payroll/HR, general ledger replacement, delivery fleet tracking, AI demand forecasting/recommendations, complex franchise administration.

## 6. Approved Technology Working Baseline

| Layer | Technology | Status |
|---|---|---|
| **Language & Runtime** | Java 21 LTS | `CONFIRMED` |
| **Architecture** | Modular Monolith | `CONFIRMED` |
| **Backend & Security** | Spring Boot, Spring MVC, Spring Security | `CONFIRMED` |
| **Presentation** | Thymeleaf, HTML, CSS, Bootstrap 5, JavaScript, Chart.js | `CONFIRMED` |
| **Database & Migrations** | PostgreSQL, Spring Data JPA / Hibernate, Flyway | `CONFIRMED` |
| **Real-Time & QR** | WebSocket / STOMP (with reconnect + server-state recovery), ZXing | `CONFIRMED` |
| **Payment** | Razorpay (via Java gateway interface + mock implementation) | `CONFIRMED` |
| **Build, Docs, Testing, Infra** | Maven, OpenAPI, JUnit, Mockito, Testcontainers, Docker & Docker Compose | `CONFIRMED` |

## 7. Current Development Stage

- **Current Phase:** Phase 01 — Project Foundation and Product Definition (updated with all owner decisions `DEC-001`–`DEC-017`; awaiting final owner review of updated pack & audit).
- **Next Phase:** Phase 02 — System Architecture and Detailed OOAD Design (do not start until Phase 01 audit is approved).

## 8. Source References

- `DOC/Restaurant_ERP_Problem_Statement_and_Solution.md` (v1.0, 24 Nov 2026)
- `DOC/Restaurant_ERP_SRS.md`
- `DOC/Restaurant_ERP_OOAD_Report.md`
- Full reconciliation: [15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md](./15-TECHNOLOGY-CONTEXT-AND-SOURCE-RECONCILIATION.md)
- Decisions & risks: [16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md](./16-OPEN-QUESTIONS-DECISIONS-AND-RISKS.md)
