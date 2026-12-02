# Generalised Waiter Application — Screen Specifications (`WTR-01` – `WTR-08`)

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Primary User:** Waiter (Individual authenticated account, generalised floor dashboard—no table assignments)  
**Last Updated:** 2026-12-02  

---

| Screen ID | Name & Purpose | Reqs / APIs | Hierarchy & Actions | Rules, Error & A11y States |
|---|---|---|---|---|
| `WTR-01` | **Waiter Overview** — Action-first floor hub | `FR-011`, `016` / `API-WTR-01` | Summary counters (`Ready to Collect`, `My Active Claims`, `Pending Calls`, `Active Tables`), priority alert strip | All tables visible to all waiters (`DEC-015`). |
| `WTR-02` | **Table Overview** — All active tables grouped | `FR-011` / `API-WTR-01` | Table cards: `Table 05`, session status, active orders, ready items, open waiter calls, basic bill status (`UNPAID`/`PAID`) | Excludes owner-only revenue/profit data. |
| `WTR-03` | **Ready-to-Collect Queue** — Mandatory claim pickup | `FR-012`, `Q-P2-06` / `API-WTR-01` | Grouped by table/order: unclaimed `READY` items with `[Collect Order]` / `[Collect Items]` (`CMP-RST-06`); already-claimed items show *"Being collected by [Waiter]"* | Atomic claim creation (`409` toast if another waiter claimed first). |
| `WTR-04` | **My Active Delivery Claims** — Tracked pickup tray | `Q-P2-06` / `API-WTR-01` | Logged-in waiter's `CLAIMED` items by table/order, collection time, `[Mark Served]`, `[Release Claim]` | Single-tap `[Mark Served]` (`>=44px`). |
| `WTR-05` | **Order & Item Delivery Confirmation** — Serve & conflicts | `FR-012`, `Q-P2-06` / `API-WTR-01` | Item checklist for claimed items, `[Confirm Served]` | Handles duplicate served, claim ownership mismatch, cancelled item, or released claim cleanly (`409`). |
| `WTR-06` | **Waiter-Call Queue** — Service requests | `FR-014`, `015` / `API-SR-01` | `Table 05` · Request type · age · `PENDING`/`ACKNOWLEDGED` · `[Acknowledge]` / `[Resolve]` (`CMP-RST-07`) | Records acting waiter ID + concurrency protection. |
| `WTR-07` | **Staff-Assisted Table Sessions** — Open, Join Code, Recover, Close | `FR-008`, `Q-P2-05` / `API-SES-03`–`05` | `[Open Table Session]` (displays 15m single-use Join Code), `[Regenerate Code]`, `[Recover / Transfer Device]`, `[Close Session]` | Confirmation modal on recovery/close; blocks close if orders unresolved or bill unpaid. |
| `WTR-08` | **Errors & Recovery** — Offline & stale-state UX | `SUP-OPS-001`, `002` | Reconnect banner, stale-data refresh CTA, permission denied & concurrency conflict alerts | Never fakes served/resolved state locally. |

