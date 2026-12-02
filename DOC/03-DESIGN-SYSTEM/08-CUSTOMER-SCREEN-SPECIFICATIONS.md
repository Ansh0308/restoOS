# Customer Application — Screen Specifications (`CUS-01` – `CUS-11`)

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Primary User:** Dine-In Customer (1 authorised ordering customer per table, mobile-first browser)  
**Last Updated:** 2026-12-02  

---

| Screen ID | Name & Purpose | Reqs / APIs | Hierarchy & Actions | Validation, Error, Offline & A11y States |
|---|---|---|---|---|
| `CUS-01` | **QR Entry & Table Identification** — Validate QR & enter 15m single-use Join Code | `FR-003`, `SUP-SEC-002` / `API-SES-01`, `02` | Restaurant identity, `Table 05` badge, 6-char Join Code input (`CMP-RST-01`), `[Join Table]`, `[Ask Waiter]` | Covers invalid QR, unopened/closed table, expired code, 5-attempt lockout, and second-device block. Never exposes join code in QR URL. |
| `CUS-02` | **Customer Menu Landing** — Hospitality-first mobile menu | `FR-004` / `API-MNU-01` | Sticky table header + `[Call Waiter]`, search bar, category pills, `CMP-RST-02` cards (4:3 photo, Veg/Non-Veg icon, `₹` price, `[+ Add]`), sticky cart bar | Unavailable items greyed out & disabled; empty search shows clear reset CTA; lazy-loaded images with `alt` text. |
| `CUS-03` | **Food Item Details** — Variants, add-ons & instructions | `FR-004`, `005` | Owner image, description, base `₹` price, required/optional modifier radios/checkboxes, instructions input, `CMP-RST-03` stepper, `[Add to Cart - ₹X]` | Inline required-modifier error; live price preview; restaurant-supplied dietary/allergen note (no fabricated guarantees). |
| `CUS-04` | **Cart & Order Review** — Edit items & place order | `FR-005`–`007`, `SUP-ORD-001` / `API-ORD-01` | Line items, modifiers, notes, steppers, remove, estimated subtotal, `[Place Order]` (with `Idempotency-Key`) | Disables double-tap during submit (`loading` state); highlights stale price changes or sold-out items returned by server. |
| `CUS-05` | **Order Confirmation** — Confirm `PLACED` order | `FR-007`, `013` | `#ORD-1042`, `Table 05`, `PLACED` badge, summary, `[Track Order]`, `[Order More]` | Prevents duplicate back-button resubmission via PRG / idempotency. |
| `CUS-06` | **Live 5-State Order Tracking** — Track `PLACED→ACCEPTED→PREPARING→READY→SERVED` | `FR-013`, `027`, `029`, `Q-P2-06` / STOMP | `CMP-RST-04` stepper, item-level readiness pills, accurate claim copy (*"Your order is on its way"* vs. *"Some items..."*), prep-issue note, `[Cancel Order]` (`PLACED` only), `[Order More]` | Reconnect banner + auto HTTP resync; no invented ETAs; `aria-live="polite"` status updates. |
| `CUS-07` | **Waiter Assistance** — Submit & track Call Waiter | `FR-014` / `API-SR-01` | Quick options (Water/Cutlery, Assistance, Bill, Note), `[Send Request]`, `PENDING`/`ACKNOWLEDGED`/`RESOLVED` status | Cooldown timer prevents tap spam; honest wording (no fake *"Waiter is 30s away"*). |
| `CUS-08` | **Combined Bill Overview** — Review full session bill | `FR-017`, `031` / `API-BIL-01` | Combined session orders, itemised lines, discounts, service charge, taxes, rounding, Total Due (`₹`), `[Pay ₹X via Razorpay]` | Server-calculated truth; informs customer full settlement applies (no split/partial in MVP). |
| `CUS-09` | **Razorpay Payment Experience** — Dynamic QR / Checkout & states | `FR-018`–`020`, `SUP-PAY-001` / `API-PAY-01`, `02` | Dynamic bill QR (if enabled) or Razorpay UPI/Checkout (same-device friendly), clear Test Mode banner in dev/demo | Explicit views for `PENDING` (*"Checking payment — do not pay again"*), `EXPIRED`, `FAILED` (retry), `VERIFIED PAID`, `RECONCILIATION_REQUIRED`. Redirect alone never shows `PAID`. |
| `CUS-10` | **Receipt & Session Completion** — Verified bill & print | `FR-017` / `API-BIL-01` | Paid receipt summary, `[Print / Save Receipt]` (`@media print`) | Inaccessible once staff closes `TableSession`. |
| `CUS-11` | **Session Recovery & Access Errors** — Non-technical error screens | `SUP-SEC-002` | Clear illustrations/icons + plain-English guidance for second-device block, session revoked, closed session, or unavailable service | Focusable heading + `[Ask Waiter for Help]` guidance. |

