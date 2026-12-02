# Typography and Content Style — RestoOS

**Document Status:** `APPROVED` *(Subject to verified self-hosted font licensing at `IMP-1.1`)*  
**Last Updated:** 2026-12-02  

---

## 1. Typography System (`DDR-003`)
- **Headings:** `Plus Jakarta Sans` (self-hosted WOFF2 or system fallback `system-ui, -apple-system, 'Segoe UI', sans-serif`).
- **Body & Tables:** `Inter` with `font-variant-numeric: tabular-nums` on all prices, bill totals, timers, and KPI tables so columns align vertically.
- **Monospace (`JetBrains Mono` / `ui-monospace`):** Used strictly for Order IDs (`#ORD-1042`), Razorpay references, and joining codes—never as decorative labels.
- **Constraints:** Minimum body size `16px` (`1rem`) on customer mobile; minimum `14px` in dense ERP tables; KDS table numbers `32px` (`2rem`).

---

## 2. Voice, Tone & Plain-English Copy Rules
- **Clear, Calm, Active Voice:** Use direct verbs (*"Place Order"*, *"Collect Items"*, *"Mark Served"*). Never expose internal technical terms (`JWT`, `HMAC`, `webhook`, `HTTP 409`) to customers.
- **Standardised Customer Messages:**
  - Invalid/closed session: *"This table session is no longer available. Please ask a waiter for assistance."*
  - Second device blocked: *"Someone at your table is already ordering. Please ask a waiter if you need to switch devices."*
  - Payment pending: *"We're checking your payment. Please do not pay again yet."*
  - Partial vs. full delivery claim: *"Some items are on their way to your table"* (partial) vs. *"Your order is on its way"* (all active items claimed).
  - Offline/reconnect: *"Connection lost. Reconnecting to keep your order updated..."*

## 3. Regional Formatting (`INR`, `Asia/Kolkata`, English)
- **Currency:** `₹1,250.00` (Indian numbering/grouping `en-IN` where supported, 2 decimal places).
- **Date & Time:** `02 Dec 2026` · `03:15 PM` (`Asia/Kolkata`, IST).
- **Table & Order Refs:** `Table 05` · `#ORD-1042` · `BILL-7701`.

