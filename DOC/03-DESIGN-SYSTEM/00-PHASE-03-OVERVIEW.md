# Phase 03 Overview — RestoOS UI/UX Design, Branding & Design System

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Phase:** Phase 03 — UI/UX Design, Branding and Design System  
**Last Updated:** 2026-12-02  
**Implementation Status:** `NOT STARTED` (documentation, design tokens & SVG prototypes only)

---

## 1. Phase Purpose & Approved Inputs

Phase 03 translates the approved Phase 01 product definition (`ef1a252`) and Phase 02 technical architecture (`dbc87a5`) into an original, accessible (WCAG 2.2 AA target), responsive, and implementation-ready design system for **RestoOS — The Operating System for Modern Restaurants**, tailored for **Java 21 + Spring Boot 3.5.x + Thymeleaf + Bootstrap 5.3.x + Chart.js 4.x + WebSocket/STOMP**.

---

## 2. Document Index (`DOC/03-DESIGN-SYSTEM/`)

| # | Document | Purpose |
|---|---|---|
| 00 | [00-PHASE-03-OVERVIEW.md](./00-PHASE-03-OVERVIEW.md) | Phase purpose, inputs, status, and document index |
| 01 | [01-DESIGN-CONTEXT-READBACK.md](./01-DESIGN-CONTEXT-READBACK.md) | 20-point verified design context readback & plan |
| 02 | [02-BRAND-AUDIT-AND-VISUAL-DIRECTION.md](./02-BRAND-AUDIT-AND-VISUAL-DIRECTION.md) | Asset audit, 3 visual concepts, decision matrix & recommendation |
| 03 | [03-DIGITAL-BRAND-GUIDELINES.md](./03-DIGITAL-BRAND-GUIDELINES.md) | Brand personality, 3 SVG logo concepts, usage & clear-space rules |
| 04 | [04-DESIGN-TOKENS.json](./04-DESIGN-TOKENS.json) | Machine-readable provisional design tokens (JSON) |
| 05 | [05-TYPOGRAPHY-AND-CONTENT-STYLE.md](./05-TYPOGRAPHY-AND-CONTENT-STYLE.md) | Font scale, voice/tone, Indian INR/IST formatting, status copy |
| 06 | [06-LAYOUT-GRID-AND-RESPONSIVE-RULES.md](./06-LAYOUT-GRID-AND-RESPONSIVE-RULES.md) | Breakpoints (320px–1920px+), role-specific grids & touch targets |
| 07 | [07-COMPONENT-LIBRARY-SPECIFICATION.md](./07-COMPONENT-LIBRARY-SPECIFICATION.md) | Reusable Thymeleaf/Bootstrap component specs (`CMP-*`) |
| 08 | [08-CUSTOMER-SCREEN-SPECIFICATIONS.md](./08-CUSTOMER-SCREEN-SPECIFICATIONS.md) | `CUS-01`–`CUS-11` mobile-first screens & states |
| 09 | [09-KITCHEN-SCREEN-SPECIFICATIONS.md](./09-KITCHEN-SCREEN-SPECIFICATIONS.md) | `KIT-01`–`KIT-08` KDS screens, item-level prep & issues |
| 10 | [10-WAITER-SCREEN-SPECIFICATIONS.md](./10-WAITER-SCREEN-SPECIFICATIONS.md) | `WTR-01`–`WTR-08` generalised dashboard & mandatory claims |
| 11 | [11-OWNER-AND-MANAGER-SCREEN-SPECIFICATIONS.md](./11-OWNER-AND-MANAGER-SCREEN-SPECIFICATIONS.md) | `OWN-01`–`OWN-20` ERP admin, reconciliation & receipts |
| 12 | [12-FUTURE-ERP-DESIGN-DIRECTION.md](./12-FUTURE-ERP-DESIGN-DIRECTION.md) | Conceptual direction for deferred Phase 3 ERP modules |
| 13 | [13-DATA-VISUALISATION-AND-DASHBOARD-GUIDELINES.md](./13-DATA-VISUALISATION-AND-DASHBOARD-GUIDELINES.md) | Chart.js 4.x KPI & chart specifications |
| 14 | [14-INTERACTION-MOTION-AND-REALTIME-GUIDELINES.md](./14-INTERACTION-MOTION-AND-REALTIME-GUIDELINES.md) | Real-time STOMP UX, sound alerts, reconnect & reduced motion |
| 15 | [15-ACCESSIBILITY-DESIGN-CHECKLIST.md](./15-ACCESSIBILITY-DESIGN-CHECKLIST.md) | WCAG 2.2 AA checklist, contrast ratios & limitations |
| 16 | [16-IMAGERY-ICONOGRAPHY-AND-ASSET-GUIDELINES.md](./16-IMAGERY-ICONOGRAPHY-AND-ASSET-GUIDELINES.md) | Food imagery, Bootstrap Icons SVG system & asset register |
| 17 | [17-PROTOTYPE-AND-USABILITY-REVIEW.md](./17-PROTOTYPE-AND-USABILITY-REVIEW.md) | SVG prototype inventory & heuristic review (*NOT USER TESTED*) |
| 18 | [18-DESIGN-TO-IMPLEMENTATION-HANDOFF.md](./18-DESIGN-TO-IMPLEMENTATION-HANDOFF.md) | Thymeleaf fragments, CSS custom properties & JS module plan |
| 19 | [19-DESIGN-REQUIREMENTS-TRACEABILITY.md](./19-DESIGN-REQUIREMENTS-TRACEABILITY.md) | `FR`/`SUP`/`NFR` → Screen → Component → Future UI Test |
| 20 | [20-DESIGN-DECISIONS-AND-SKILL-REGISTER.md](./20-DESIGN-DECISIONS-AND-SKILL-REGISTER.md) | `DDR-001`–`DDR-014` & design skill/tool audit |
| 21 | [21-DESIGN-OPEN-QUESTIONS-AND-CHANGE-REQUESTS.md](./21-DESIGN-OPEN-QUESTIONS-AND-CHANGE-REQUESTS.md) | Unresolved brand choices, risks & owner questions |
| 22 | [22-DESIGN-QA-AND-HANDOFF-CHECKLIST.md](./22-DESIGN-QA-AND-HANDOFF-CHECKLIST.md) | Independent design QA findings & verification |
| 23 | [23-PHASE-03-APPROVAL-CHECKLIST.md](./23-PHASE-03-APPROVAL-CHECKLIST.md) | Owner visual-direction & phase sign-off gate |
| 24 | [24-PROGRESS-AND-HANDOFF.md](./24-PROGRESS-AND-HANDOFF.md) | Current state, pending items & next step (`IMP-1.1`) |

Visual SVG prototypes & logos live in `DOC/03-DESIGN-SYSTEM/ASSETS/` (`LOGO-CONCEPTS/`, `CUSTOMER/`, `KITCHEN/`, `WAITER/`, `OWNER/`).

