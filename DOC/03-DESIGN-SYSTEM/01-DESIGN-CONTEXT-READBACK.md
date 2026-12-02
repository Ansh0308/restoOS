# Design Context Readback — RestoOS Phase 03

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 20-Point Design Context Readback

1. **What RestoOS Does:** Integrated single-restaurant-per-deployment ERP & QR dine-in ordering web app (`DOC/01-PRODUCT-DEFINITION/01-PROJECT-CONTEXT.md`).
2. **Primary Users:** Customers (1 ordering customer per table, no login), Kitchen Staff, Waiters (generalised dashboard), Managers, Owners, Optional Cashiers (`04-PERSONAS-AND-USER-NEEDS.md`).
3. **Main Workflow:** Staff opens `TableSession` → 1 customer scans QR + enters 15-min single-use HMAC join code → browses `INR` menu → places order (`PLACED`) → Kitchen explicitly accepts (`ACCEPTED`) → `PREPARING` (item-level) → `READY` → Waiter creates mandatory item-level `DeliveryClaim` → delivers & marks `SERVED` → Combined bill → Razorpay / Cash → Verified `PAID` → Browser receipt → Staff closes session (`08-USER-FLOWS.md`, `DOC/02-TECHNICAL-ARCHITECTURE/12`, `13`, `14`).
4. **Approved MVP Scope:** 25 core dine-in modules (`03-MVP-SCOPE-AND-FEATURE-PRIORITIES.md` §3).
5. **Deferred ERP Capabilities:** Inventory, recipes/BOM, vendors/POs, wastage, expenses, cash drawer, shifts, accounting exports (`FR-032`–`036`, `039`), split/partial bills, waiter table assignments (`FR-030`), thermal printers, multi-branch (`FR-037`), loyalty (`FR-038`), takeaway/delivery (`FR-040`).
6. **Confirmed Tech Stack:** Java 21 LTS, Spring Boot 3.5.x, Spring MVC, Spring Security, Thymeleaf, HTML/CSS/Bootstrap 5.3.x/JS, PostgreSQL 16, Flyway, WebSocket/STOMP, ZXing 3.5.x, Chart.js 4.x, Razorpay (`razorpay-java` 1.4.x), Modular Monolith (`DOC/02-TECHNICAL-ARCHITECTURE/02-TECHNOLOGY-STACK-AND-DECISION-MATRIX.md`). No React/Angular/Vue SPA.
7. **Existing Navigation & Screens:** `07-SITEMAP-AND-NAVIGATION.md` & `09-LOW-FIDELITY-WIREFRAMES.md` (`SCR-CUS-01`–`05`, `SCR-KIT-01`, `SCR-WTR-01`, `SCR-OWN-01`–`05`).
8. **Approved Order Lifecycle:** Strictly 5 states: `PLACED → ACCEPTED → PREPARING → READY → SERVED` (`REJECTED`, `CANCELLED` exceptions; no `OUT_FOR_DELIVERY`, `COMPLETED`, `ON_HOLD` in normal lifecycle; `DEC-012`).
9. **Customer-Session Restrictions:** Staff-opened session; 15-min single-use HMAC-SHA256 join code (max 5 attempts); 1 active customer device; second device blocked; staff-authorised recovery; closure invalidates credentials (`Q-P2-05`, `ADR-004`).
10. **Kitchen Item-Level Prep:** Mandatory in MVP (`FR-029`, `DEC-014`); separate `PreparationIssue` entity blocks readiness while `OPEN` (`Q-P2-03`).
11. **Generalised Waiter Dashboard:** All authenticated waiters see all tables; no mandatory table assignments (`DEC-015`, `FR-030` deferred).
12. **Mandatory Delivery Claims:** `DeliveryClaim` + `DeliveryClaimItem` before `SERVED`; accurate customer wording (*"Your order is on its way"* vs. *"Some items are on their way to your table"*) without adding a 6th order state (`Q-P2-06`, `ADR-006`).
13. **Billing & Payment Behaviour:** Combined table bill (`BigDecimal`/`NUMERIC`), `INR` + `Asia/Kolkata`, configurable taxes/discounts/service charges/rounding, full settlement, Razorpay (dynamic QR preferred or Orders/Checkout fallback) + manual cash, browser-printable receipts (`14-BILLING-AND-RAZORPAY-ARCHITECTURE.md`).
14. **Owner Analytics:** 15 defined metrics (`RPT-01`–`RPT-15`) in `15-REPORTING-AND-ANALYTICS-DESIGN.md`.
15. **Existing Brand Decisions:** Name **RestoOS**, tagline **The Operating System for Modern Restaurants** (`DEC-004`). Visual identity, logo, palette, typography not yet approved.
16. **Accessibility Requirements:** WCAG 2.2 AA target, >=4.5:1 text contrast, >=44×44px touch targets for primary/operational actions, colour-independent status cues, `prefers-reduced-motion` (`11-NON-FUNCTIONAL-AND-SECURITY-REQUIREMENTS.md`).
17. **Available Assets:** Markdown specs, Mermaid/PlantUML architecture diagrams (`DOC/02-TECHNICAL-ARCHITECTURE/DIAGRAMS/`).
18. **Missing Assets:** Real restaurant logo, food photography, finalised RestoOS logo, approved palette/fonts, pilot restaurant menu/GST details (`RESTAURANT CONTENT REQUIRED`).
19. **Current Repository Status:** Branch `main` synced with `origin/main` at `dbc87a5` (`nothing to commit, working tree clean`).
20. **Open Technical Dependencies (Preserved):** Java 21 local PATH setup (`IMP-1.1`), deferred PlantUML/Mermaid CLI rendering, Razorpay QR Codes API verification (`IMP-2.5`), pre-commercial legal/GST/retention policies (`Q-PRE-01`).

