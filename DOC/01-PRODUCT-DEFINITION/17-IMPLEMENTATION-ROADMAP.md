# Implementation Roadmap — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Roadmap Alignment

Preserves the **three-phase implementation plan** from `DOC/Restaurant_ERP_SRS.md` (§9), updated for **PostgreSQL** (`DEC-002`), **single-restaurant deployment** (`DEC-008`), **one ordering customer per table** (`DEC-009`), **Razorpay** (`DEC-010`), **5-state order lifecycle + item-level prep** (`DEC-012`, `DEC-014`), and **generalised waiter dashboard** (`DEC-015`).

---

## 2. Three-Phase Implementation Plan

### Implementation Phase 1 — Foundation and QR Ordering
- **Scope:**
  - Single-restaurant profile & settings (`INR`, `Asia/Kolkata`, English, configurable tax rules) (`FR-001`)
  - Staff authentication & least-privilege RBAC (`FR-024`)
  - Menu, categories, items, modifiers, availability (`FR-023`)
  - Tables & ZXing non-guessable/revocable QR codes (`FR-002`)
  - Staff-opened `TableSession` & single-customer QR join with second-device lock (`FR-003`, `FR-008`, `SUP-SEC-001`, `SUP-SEC-002`)
  - Customer menu browsing, cart, server-side price/availability check, idempotent order submit, `BigDecimal`/`NUMERIC` snapshots (`FR-004`–`FR-007`, `SUP-ORD-001`)
  - Basic owner order view & foundational audit logging (`FR-013`, `FR-026`)
- **Dependencies:** Phase 02 PostgreSQL schema, Spring Boot modular monolith architecture, and session-recovery design (`Q-P2-01`).
- **Exit Condition:** Staff can open a table session, one customer can scan the table QR, browse the menu, and submit a valid order persisted with snapshots in **PostgreSQL** and visible in the owner view.

---

### Implementation Phase 2 — Live Operations and Razorpay Payments
- **Scope:**
  - WebSocket/STOMP real-time updates with reconnect & full server-state reload (`FR-009`, `FR-016`, `SUP-OPS-001`)
  - KDS: explicit acceptance (`PLACED`→`ACCEPTED`→`PREPARING`→`READY`), item-level readiness (`FR-029`), rejections, and separate prep-issue flags (`FR-010`, `DEC-012`, `DEC-014`)
  - Generalised Waiter Dashboard (no table assignments): table-grouped view, ready queue, `READY`→`SERVED`, waiter calls (`PENDING`→`ACKNOWLEDGED`→`RESOLVED`), individual attribution & concurrency protection (`FR-011`, `FR-012`, `FR-014`, `FR-015`, `SUP-OPS-002`)
  - Customer live 5-state tracking & pre-acceptance cancellation (`FR-013`, `FR-027`)
  - Combined table billing (full settlement, configurable taxes/discounts/service charges/rounding, browser-printable receipt) (`FR-017`, `FR-031`, `DEC-013`, `DEC-016`)
  - Razorpay integration via Java interface + Mock impl, env-var secrets, server-side order creation, signed webhook/amount/currency/idempotency verification, manual cash recording, manual recovery path (`FR-018`–`FR-021`, `FR-028`, `SUP-PAY-001`)
  - Staff post-acceptance cancellations & refunds (`FR-027`)
  - Owner live operations dashboard, Chart.js analytics, and full audit controls (`FR-022`, `FR-025`, `FR-026`)
- **Dependencies:** Phase 1 complete; Razorpay test-mode account capability verification (`Q-P2-02`); hold-flag & waiter-concurrency design (`Q-P2-03`, `Q-P2-04`).
- **Exit Condition:** Complete dine-in ordering, KDS, generalised waiter, service-request, combined billing, Razorpay test-mode/mock verification, and session-closure lifecycle passes end-to-end acceptance tests.

---

### Implementation Phase 3 — ERP Expansion and Hardening
- **Scope:**
  - Ingredient inventory, units, stock movements, low-stock alerts (`FR-032`)
  - Versioned recipes/BOM, stock reservation at acceptance & consumption at prep (`FR-033`, `SUP-INV-001`)
  - Vendors, purchase orders, goods receiving, wastage, adjustments, estimated food cost (`FR-034`, `FR-035`)
  - Expenses, cash drawer open/close & reconciliation (`SUP-INV-001`)
  - Staff shifts (`FR-036`), accounting/tax CSV exports (`FR-039`)
  - Deferred enhancements only if approved: split/partial bills, waiter table assignments (`FR-030`), thermal printers, Gujarati/Hindi, multi-branch (`FR-037`), loyalty (`FR-038`), takeaway/delivery (`FR-040`)
  - Regression testing, security hardening, backup/restore verification, Docker deployment packaging
- **Dependencies:** Phase 2 stable; commercial/pilot legal, GST, and retention confirmation (`Q-PRE-01`).
- **Exit Condition:** Stock and financial records reconcile, regression/security/recovery tests pass, and deployment readiness is supported by measured evidence.
