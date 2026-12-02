# Reusable Component Library Specification — RestoOS

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Implementation Target:** Thymeleaf Fragments + Bootstrap 5.3.x + CSS Custom Properties  
**Last Updated:** 2026-12-02  

---

## 1. Foundation, Navigation, Feedback & Data Components (`CMP-*`)

| ID | Component | Variants & Sizes | States & Accessibility |
|---|---|---|---|
| `CMP-BTN-01` | **Button / Icon Button** | `primary` (`#142D27`), `accent` (`#16836D`), `outline`, `danger` (`#991B1B`); `sm` (36px desktop), `md` (44px), `kds` (48px) | `hover`, `focus-visible` (`2px #16836D`), `disabled`, `loading` (spinner + `aria-busy`). Icon-only buttons require `aria-label`. |
| `CMP-FRM-01` | **Form Controls** | Text, Numeric, Password, Search, Select, Checkbox, Radio, Switch, Textarea, Date-Range | Persistent `<label>` (never placeholder-only), helper text, inline `invalid-feedback` (`aria-describedby`). |
| `CMP-NAV-01` | **App Header / Sidebar / Mobile Nav** | Customer sticky header + bottom bar; Staff collapsible sidebar; KDS top status bar | `<nav aria-label="...">`, `aria-current="page"`, skip-to-content link. |
| `CMP-FDB-01` | **Alerts, Toasts, Modals, Drawers, Loaders** | `success`, `warning`, `danger`, `info`; Confirmation Modal; Skeleton; Empty State; Connectivity Banner | `role="status"` / `aria-live="polite"` for updates; focus-trapped modals with `Esc` close. |
| `CMP-DAT-01` | **Management Table, Toolbar, KPI Card, Chart Container, Timeline** | Search/filter toolbar, sortable columns, pagination; tabular-nums KPIs | `<th scope="col">`, responsive horizontal scroll, chart accessible summary table/caption. |

---

## 2. Restaurant-Specific Components (`CMP-RST-*`)

| ID | Component | Purpose & Anatomy | Key States & Rules |
|---|---|---|---|
| `CMP-RST-01` | **Table Identity & Session Join Form** | Displays Restaurant Name + `Table 05` badge + 6-char Join Code input + `Join Table` CTA | Error states for expired/invalid code, 5-attempt lockout, or second-device block. |
| `CMP-RST-02` | **Food Item Card & Detail Modal/Drawer** | 4:3 owner photo (or clean placeholder), Veg/Non-Veg SVG indicator, title, description, `₹` price, `[+ Add]` / modifier modal | Unavailable badge disables add; required modifier validation inline. |
| `CMP-RST-03` | **Quantity Stepper & Sticky Cart Bar** | `[- 1 +]` (44×44px buttons) + bottom sticky bar (`2 items · ₹480 · View Cart`) | Loading lock on submit; price/availability diff alert on stale cart. |
| `CMP-RST-04` | **Customer 5-State Order Timeline & Item Readiness** | Visual stepper (`PLACED`→`ACCEPTED`→`PREPARING`→`READY`→`SERVED`) + per-item readiness pills + accurate delivery note | Shows *"Your order is on its way"* only if all active items are claimed; *"Some items are on their way"* if partial. |
| `CMP-RST-05` | **Kitchen Order Ticket (`KDS`)** | High-contrast header (`TABLE 05 · #ORD-1042 · 4m ago`), item list with modifiers/notes, item `[Ready]` toggles, `[Accept]`/`[Reject]`/`[Flag Issue]` | `>=48px` buttons; open `PreparationIssue` highlights affected item and disables `[Ready]`. |
| `CMP-RST-06` | **Waiter Collection Card & Delivery Claim Badge** | Table-grouped ready items, `[Collect Order]` / `[Collect Items]`, active claim badge (*"Collected by Rahul"*), `[Mark Served]` | Optimistic-lock conflict toast if another waiter claimed/served first. |
| `CMP-RST-07` | **Waiter Service Request Card** | `Table 05` · Request type · elapsed timer · `[Acknowledge]` / `[Resolve]` | Records acting waiter; updates live across all waiter screens. |
| `CMP-RST-08` | **Combined Bill, Razorpay Panel & Printable Receipt** | Itemised bill lines, configurable discount/service charge/tax/rounding, `Pay ₹X via Razorpay`, QR/Checkout view, status panel, `@media print` receipt | Never marks `PAID` on redirect alone; distinct `PENDING`, `FAILED`, `EXPIRED`, `CONFLICT_RECONCILIATION_REQUIRED` states. |
| `CMP-RST-09` | **QR Code Card (Owner)** | ZXing QR preview, `Table 05` label, `[Download PNG]` / `[Print]`, `[Revoke & Regenerate]` (with confirmation modal) | Visually distinct from temporary 15-min Join Code display. |

