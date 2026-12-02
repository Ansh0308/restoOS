# Owner and Manager Administration — Screen Specifications (`OWN-01` – `OWN-20`)

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Primary User:** Owner & Manager (plus Cashier for `OWN-12`–`14`, `OWN-20` per RBAC matrix)  
**Last Updated:** 2026-12-02  

---

| Screen ID | Name & Purpose | Reqs | Key Features, Hierarchy & Constraints |
|---|---|---|---|
| `OWN-01` | **Owner Dashboard** | `FR-022`, `025` | KPI cards (`Net Sales`, `Verified Collected`, `Total Orders`, `Active Tables`, `Open Bills`, `Pending KDS`, `Ready Food`, `Waiter Calls`), date-range filter, Chart.js sales & peak-hour charts. Clearly separates live ops from historical range. |
| `OWN-02` | **Live Operations** | `FR-022` | Real-time table sessions, 5-state order counts, prep issues, pending waiter calls, pending Razorpay attempts, drill-down drawers. |
| `OWN-03` | **Menu Category Management** | `FR-023` | Search, sortable category list, display order, create/edit modal, active toggle. |
| `OWN-04` | **Food Item Management** | `FR-023` | Filterable/paginated table: thumbnail, name, category, `₹` price, availability switch, edit/archive. |
| `OWN-05` | **Food Item Create/Edit Form** | `FR-023` | Name, category, description, image upload (size/MIME preview), `₹` price (`BigDecimal`), modifier group links, availability. Preserves past order snapshots. |
| `OWN-06` | **Modifier Management** | `FR-023` | Modifier groups, required/max-select rules, option `₹` price deltas, option availability. |
| `OWN-07` | **Table Management** | `FR-002` | Table code, optional dining area, capacity, active session state, QR link. No waiter-assignment fields. |
| `OWN-08` | **QR Management** | `FR-002` | `CMP-RST-09` ZXing QR preview, `[Download PNG]` / `[Print]`, `[Revoke & Regenerate QR]` (confirmation modal). Visually distinct from 15m Join Code. |
| `OWN-09` | **Staff Management** | `FR-024` | Individual staff accounts (name, username, role, active status), create/edit/deactivate. |
| `OWN-10` | **Roles & Permissions** | `FR-024` | Clear read-only/preset role explanations (`Owner`, `Manager`, `Kitchen`, `Waiter`, `Cashier`)—no arbitrary broken permission matrices. |
| `OWN-11` | **Order Management** | `FR-013`, `027` | Search/filter by table, date, 5 states + `REJECTED`/`CANCELLED`; event timeline; staff cancel/reject with mandatory reason. |
| `OWN-12` | **Billing Management** | `FR-017`, `031` | Combined table bills, settlement status, order breakdown, taxes/discounts/rounding, authorised manual cash button. |
| `OWN-13` | **Payment & Reconciliation** | `FR-019`–`021`, `028` | Razorpay attempts (`INITIATED`, `PENDING`, `SUCCESSFUL`, `FAILED`, `EXPIRED`), manual cash, `CONFLICT_RECONCILIATION_REQUIRED` / excess-payment alerts, provider refs. |
| `OWN-14` | **Refund & Cancellation Mgmt** | `FR-027` | Mandatory reason capture, linked `Refund` initiation, `INITIATED` / `PROCESSED` / `FAILED` status (never implies instant provider guarantee). |
| `OWN-15` | **Sales Reports** | `FR-025` | Date/timezone (`Asia/Kolkata`) filters, revenue trend line chart, payment-method donut, category bar chart, metric definitions. |
| `OWN-16` | **Food Item Performance** | `FR-025` | Top/least ordered items by quantity & `₹` revenue (no unapproved food-cost/profit claims). |
| `OWN-17` | **Operational Analytics** | `FR-025` | Peak hours bar chart, avg prep & service durations, waiter call response times, cancellation/rejection reason breakdown. |
| `OWN-18` | **Audit History** | `FR-026` | Filterable immutable `AuditEvent` log (actor, action, timestamp, entity, reason)—redacts secrets/raw credentials. |
| `OWN-19` | **Restaurant Settings** | `FR-001`, `031` | Profile, `INR`, `Asia/Kolkata`, configurable tax/discount/service-charge/rounding rules (owner-only; no hardcoded GST). |
| `OWN-20` | **Printable Receipts & Bills** | `FR-017` | Clean `@media print` monochrome receipt layout (restaurant info, bill ref, IST date/time, items, taxes, total, payment status). |

