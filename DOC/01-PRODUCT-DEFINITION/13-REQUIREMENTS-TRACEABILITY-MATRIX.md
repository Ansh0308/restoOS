# Requirements Traceability Matrix — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  
**Test Execution Status:** All future tests are `NOT RUN` (Phase 01 — no code exists).

---

## 1. Functional Requirements (`FR-001` – `FR-040`)

| Req ID | Priority (Orig. / Updated) | User Story | Persona | Use Case | Screen / Flow | Business Rule | Future Test ID | Impl. Phase |
|---|---|---|---|---|---|---|---|---|
| `FR-001` | P0 / MUST | `US-OWN-001` | Owner, Manager | `UC-06` | `SCR-OWN-01` / Flow 2.4 | `BR-AUD-01` | `TST-CFG-001` (`NOT RUN`) | 1 |
| `FR-002` | P0 / MUST | `US-OWN-001` | Owner, Manager | `UC-06` | `SCR-OWN-03` / Flow 15 | `BR-QR-01` | `TST-QR-001` (`NOT RUN`) | 1 |
| `FR-003` | P0 / MUST | `US-CUS-001` | Customer | `UC-01` | `SCR-CUS-01` / Flow 1 | `BR-QR-01`–`02` | `TST-QR-002` (`NOT RUN`) | 1 |
| `FR-004` | P0 / MUST | `US-CUS-002` | Customer | `UC-02` | `SCR-CUS-01`, `02` / Flow 2 | `BR-ORD-01` | `TST-MNU-001` (`NOT RUN`) | 1 |
| `FR-005` | P0 / MUST | `US-CUS-003` | Customer | `UC-02` | `SCR-CUS-02`, `03` / Flow 3 | `BR-ORD-01` | `TST-CRT-001` (`NOT RUN`) | 1 |
| `FR-006` | P0 / MUST | `US-CUS-003` | Customer | `UC-02` | `SCR-CUS-03` / Flow 3 | `BR-ORD-01` | `TST-ORD-001` (`NOT RUN`) | 1 |
| `FR-007` | P0 / MUST | `US-CUS-003` | Customer | `UC-02` | `SCR-CUS-03` / Flow 3 | `BR-ORD-02`, `03` | `TST-ORD-002` (`NOT RUN`) | 1 |
| `FR-008` | P0 / MUST | `US-CUS-001`, `004`, `US-OWN-002` | Customer, Staff | `UC-01`, `02` | `SCR-CUS-01`, `03`, `WTR-01` / Flow 1, 4 | `BR-QR-02`, `03` | `TST-SES-001` (`NOT RUN`) | 1 |
| `FR-009` | P0 / MUST | `US-KIT-001` | Kitchen, Waiter, Owner | `UC-02`, `03` | `SCR-KIT-01`, `WTR-01`, `OWN-01` | `BR-ORD-04` | `TST-RT-001` (`NOT RUN`) | 2 |
| `FR-010` | P0 / MUST | `US-KIT-001`, `002` | Kitchen Staff | `UC-03` | `SCR-KIT-01` / Flow 6, 7 | `BR-ORD-04`–`06` | `TST-KDS-001` (`NOT RUN`) | 2 |
| `FR-011` | P0 / MUST | `US-WTR-001` | Waiter | `UC-04` | `SCR-WTR-01` / Flow 8 | `BR-WTR-01` | `TST-WTR-001` (`NOT RUN`) | 2 |
| `FR-012` | P0 / MUST | `US-WTR-001` | Waiter | `UC-04` | `SCR-WTR-01` / Flow 8 | `BR-ORD-05`, `BR-WTR-01` | `TST-WTR-002` (`NOT RUN`) | 2 |
| `FR-013` | P0 / MUST | `US-CUS-004` | Customer | `UC-02` | `SCR-CUS-04` / Flow 5 | `BR-ORD-05` | `TST-CUS-001` (`NOT RUN`) | 1–2 |
| `FR-014` | P0 / MUST | `US-CUS-005` | Customer | `UC-04` | `SCR-CUS-04` / Flow 9 | `BR-SR-01` | `TST-SR-001` (`NOT RUN`) | 2 |
| `FR-015` | P0 / MUST | `US-WTR-002` | Waiter, Manager | `UC-04` | `SCR-WTR-01` / Flow 9 | `BR-SR-01`, `BR-WTR-01` | `TST-SR-002` (`NOT RUN`) | 2 |
| `FR-016` | P0 / MUST | `US-KIT-001`, `US-WTR-001`, `002` | Kitchen, Waiter | `UC-03`, `04` | `SCR-KIT-01`, `WTR-01` | `BR-SR-01` | `TST-NTF-001` (`NOT RUN`) | 2 |
| `FR-017` | P0 / MUST | `US-PAY-001` | Customer, Cashier, Owner | `UC-05` | `SCR-CUS-05` / Flow 10 | `BR-BILL-01`, `02` | `TST-BIL-001` (`NOT RUN`) | 2 |
| `FR-018` | P0 / MUST | `US-PAY-001` | Customer | `UC-05` | `SCR-CUS-05` / Flow 11 | `BR-PAY-01` | `TST-PAY-001` (`NOT RUN`) | 2 |
| `FR-019` | P0 / MUST | `US-PAY-001` | System, Razorpay | `UC-05` | `SCR-CUS-05` / Flow 11, 12 | `BR-PAY-01` | `TST-PAY-002` (`NOT RUN`) | 2 |
| `FR-020` | P0 / MUST | `US-PAY-001` | System, Owner, Cashier | `UC-05` | `SCR-OWN-05` / Flow 11, 12 | `BR-PAY-02` | `TST-PAY-003` (`NOT RUN`) | 2 |
| `FR-021` | P0 / MUST | `US-PAY-002` | Cashier, Manager, Owner | `UC-05` | `SCR-OWN-05` / Flow 12 | `BR-PAY-01`, `BR-AUD-01` | `TST-PAY-004` (`NOT RUN`) | 2 |
| `FR-022` | P0 / MUST | `US-OWN-002`, `003` | Owner, Manager | `UC-06` | `SCR-OWN-01` / Flow 16 | `BR-REP-01` | `TST-OWN-001` (`NOT RUN`) | 2 |
| `FR-023` | P0 / MUST | `US-OWN-001` | Owner, Manager | `UC-06` | `SCR-OWN-02` / Flow 15 | `BR-ORD-02`, `BR-AUD-01` | `TST-MNU-002` (`NOT RUN`) | 1 |
| `FR-024` | P0 / MUST | `US-OWN-001` | Owner, Manager | `UC-06` | `SCR-OWN-04` / Flow 15 | `BR-AUD-01` | `TST-SEC-001` (`NOT RUN`) | 1 |
| `FR-025` | P0 / MUST | `US-OWN-003` | Owner, Manager | `UC-06` | `SCR-OWN-05` / Flow 16 | `BR-REP-01` | `TST-REP-001` (`NOT RUN`) | 2 |
| `FR-026` | P0 / MUST | `US-OWN-001`, `003` | Owner, System | `UC-06` | `SCR-OWN-05` | `BR-AUD-01` | `TST-AUD-001` (`NOT RUN`) | 1–2 |
| `FR-027` | P0 / MUST | `US-CUS-004`, `US-KIT-002`, `US-OWN-003` | Customer (pre), Kitchen, Manager, Owner | `UC-02`, `03`, `06` | `SCR-CUS-04`, `KIT-01`, `OWN-05` | `BR-ORD-06`, `BR-PAY-03` | `TST-CAN-001` (`NOT RUN`) | 2 |
| `FR-028` | P0 / MUST | `US-PAY-002` | Manager, Owner, Cashier | `UC-05` | `SCR-OWN-05` / Flow 12 | `BR-PAY-01`, `BR-AUD-01` | `TST-REC-001` (`NOT RUN`) | 2 |
| `FR-029` | P1 / **MUST (MVP)** | `US-KIT-001` | Kitchen, Waiter | `UC-03`, `04` | `SCR-KIT-01`, `CUS-04` | `BR-ORD-05` | `TST-KDS-002` (`NOT RUN`) | 2 |
| `FR-030` | P1 / **DEFERRED** | *(Post-MVP Story TBD)* | Owner, Waiter, Kitchen | *(Deferred)* | *(Post-MVP)* | `DEC-015` (generalised MVP) | `TST-FLR-001` (`NOT RUN`) | 3 (opt.) |
| `FR-031` | P1 / SHOULD | `US-PAY-001` | Owner, Manager, Cashier | `UC-05`, `06` | `SCR-OWN-05` | `BR-BILL-02`, `BR-AUD-01` | `TST-BIL-002` (`NOT RUN`) | 2 |
| `FR-032` | P1 / SHOULD | `US-INV-001` | Owner, Manager | *(Phase 3)* | ERP Inventory / Flow 17 | `BR-INV-01` | `TST-INV-001` (`NOT RUN`) | 3 |
| `FR-033` | P1 / SHOULD | `US-INV-001` | Owner, Manager | *(Phase 3)* | ERP Recipes / Flow 17 | `BR-INV-01` | `TST-INV-002` (`NOT RUN`) | 3 |
| `FR-034` | P1 / SHOULD | `US-INV-001` | Owner, Manager | *(Phase 3)* | ERP Purchasing / Flow 17 | `BR-INV-01` | `TST-INV-003` (`NOT RUN`) | 3 |
| `FR-035` | P1 / SHOULD | `US-INV-001` | Owner, Manager | *(Phase 3)* | ERP Reports / Flow 17 | `BR-REP-01`, `BR-INV-01` | `TST-INV-004` (`NOT RUN`) | 3 |
| `FR-036` | P2 / COULD | *(Phase 3 Shift Story TBD)* | Owner, Manager | *(Phase 3)* | ERP Shifts | `BR-AUD-01` | `TST-SHF-001` (`NOT RUN`) | 3 |
| `FR-037` | P2 / WON'T (MVP) | *(Excluded MVP — `DEC-008`)* | Owner | *(Optional)* | Multi-Branch | `DEC-008` | `TST-BRN-001` (`NOT RUN`) | 3 (opt.) |
| `FR-038` | P2 / WON'T (MVP) | *(Excluded MVP)* | Owner, Customer | *(Optional)* | Loyalty / Promo | `NFR-SEC-08` | `TST-LOY-001` (`NOT RUN`) | 3 (opt.) |
| `FR-039` | P2 / COULD | *(Phase 3 Export Story TBD)* | Owner | *(Phase 3)* | `SCR-OWN-05` / ERP Reports | `BR-REP-01` | `TST-EXP-001` (`NOT RUN`) | 3 |
| `FR-040` | P2 / WON'T (MVP) | *(Excluded MVP)* | Customer, Owner | *(Optional)* | Takeaway / Delivery | Core MVP stable | `TST-CHN-001` (`NOT RUN`) | 3 (opt.) |

---

## 2. Supplemental & Non-Functional Traceability

| ID | Story / Owner | Module / Scope | Business Rule / Control | Future Test ID | Impl. Phase |
|---|---|---|---|---|---|
| `SUP-SEC-001` | `US-CUS-001` | QR & Sessions | `BR-QR-01`, `BR-QR-03`, `NFR-SEC-03` | `TST-SEC-002` (`NOT RUN`) | 1 |
| `SUP-SEC-002` | `US-CUS-001`, `US-OWN-002` | Single-Customer Session | `BR-QR-02`, `NFR-SEC-03` | `TST-SEC-003` (`NOT RUN`) | 1–2 |
| `SUP-ORD-001` | `US-CUS-003` | Order Mgmt | `BR-ORD-03`, `NFR-REL-01` | `TST-ORD-003` (`NOT RUN`) | 1 |
| `SUP-PAY-001` | `US-PAY-001` | Razorpay Payments | `BR-PAY-01`, `BR-PAY-02`, `NFR-SEC-07` | `TST-PAY-005` (`NOT RUN`) | 2 |
| `SUP-OPS-001` | `US-CUS-004`, `US-KIT-001` | Real-Time | `NFR-RT-01` | `TST-RT-002` (`NOT RUN`) | 2 |
| `SUP-OPS-002` | `US-WTR-001`, `002` | Generalised Waiter | `BR-WTR-01`, `NFR-REL-01` | `TST-WTR-003` (`NOT RUN`) | 2 |
| `SUP-INV-001` | `US-INV-001` | Phase 3 ERP | `BR-INV-01` | `TST-INV-005` (`NOT RUN`) | 3 |
| `NFR-PERF-01`–`NFR-REC-01` | Cross-cutting | All Modules | Performance, Reliability, Accessibility, `INR` | `TST-NFR-001`+ (`NOT RUN`) | 1–3 |
| `NFR-SEC-01`–`NFR-SEC-09` | Cross-cutting | Auth, Sessions, Razorpay | RBAC, Isolation, Env Secrets, Signatures | `TST-SEC-004`+ (`NOT RUN`) | 1–3 |
