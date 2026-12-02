# Layout, Grid and Responsive Rules — RestoOS

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Breakpoints & Role-Specific Layouts (`DDR-005`)
Evaluated across `320px`, `375px`, `390px`, `430px`, `768px`, `1024px`, `1280px`, `1440px`, and `1920px`:

| Surface | Primary Device | Layout & Navigation Pattern |
|---|---|---|
| **Customer** | Mobile Portrait (320px–430px; max 640px centered on desktop) | Single-column, sticky top table header (`Table 05` + `Call Waiter`), horizontal scrollable category pills, bottom sticky cart bar, bottom nav (`Menu`, `Orders`, `Bill`). No sidebar. |
| **Kitchen (KDS)** | Tablet / Wall Display (1024px–1920px) | Full-width 3-column or 4-column ticket grid (`Incoming` / `Preparing` / `Ready`), 16px gutters, `>=48×48px` action buttons, high-contrast header with live STOMP badge. |
| **Waiter** | Mobile / Tablet (360px–1024px) | Mobile-first single/two-column card stack; top filter tabs (`Ready to Collect`, `My Claims`, `Tables`, `Calls`); bottom/top quick nav; `>=44×44px` tap targets. |
| **Owner / Manager** | Desktop (1280px–1920px; collapsible drawer <1024px) | Collapsible left sidebar (`240px`), fluid main workspace (`max-width: 1360px`), 4-card KPI row, searchable management tables with horizontal scroll wrapper (`table-responsive`) on tablet/mobile. |

## 2. Navigation Separation
- **Customer:** `Menu` · `Cart` · `Orders` · `Bill` · `Call Waiter` (no account/profile tabs).
- **Kitchen:** `Incoming` · `Preparing` · `Ready` · `Issues` · `Recent History`.
- **Waiter:** `Overview` · `Ready to Collect` · `My Active Claims` · `Tables` · `Waiter Calls`.
- **Owner/Manager:** `Dashboard` · `Live Ops` · `Orders` · `Tables & QR` · `Menu` · `Staff` · `Billing` · `Payments` · `Refunds` · `Reports` · `Audit` · `Settings` *(Future ERP modules hidden from active MVP nav)*.

