# Kitchen Display System — Screen Specifications (`KIT-01` – `KIT-08`)

**Document Status:** `APPROVED` *(Dark KDS `#0F1E1A` approved as default theme `Q-P3-03`; shared semantic tokens also support light KDS variant)*  
**Primary User:** Kitchen Staff (Tablet / Large Display, high-contrast dark touch UI)  
**Last Updated:** 2026-12-02  

---

| Screen ID | Name & Purpose | Reqs / APIs | Hierarchy & Actions | Rules, Error & A11y States |
|---|---|---|---|---|
| `KIT-01` | **Staff Login** — Shared staff auth | `FR-024` / `API-AUTH-01` | Username/password form, inline validation | Visible `<label>`s, `>=44px` inputs. |
| `KIT-02` | **Incoming Order Queue (`PLACED`)** — Explicit accept/reject | `FR-009`, `010`, `027` / `API-KDS-01` | `CMP-RST-05` tickets sorted oldest-first: large `TABLE 05`, `#ORD-1042`, order age, quantities, modifiers, notes, `[Accept Order]` (48px), `[Reject]` (modal with mandatory reason) | Audio/visual alert toggle (respects browser autoplay); optimistic lock conflict toast. |
| `KIT-03` | **Preparation Board (`ACCEPTED` / `PREPARING`)** — Active cooking | `FR-010` / `API-KDS-01` | Columns/tabs for `Accepted` & `Preparing`, real timestamp elapsed timers, `[Start Preparing]`, `[Mark Ready]` (button-driven, no drag-and-drop) | Never shows payment/financial data; `Mark Order Ready` disabled until all active items are `READY` & no `OPEN` issue. |
| `KIT-04` | **Detailed Order Ticket** — Full ticket modal/drawer | `FR-010` | Expanded view of modifiers, allergy/prep notes, item history | Keyboard `Esc` closes & returns focus. |
| `KIT-05` | **Item-Level Preparation** — Independent item toggles | `FR-029` / `API-KDS-02` | Per-item rows showing `ACCEPTED`, `PREPARING`, `READY`, `CANCELLED`/`REJECTED` + 48px `[Mark Item Ready]` | Uses approved `OrderItemStatus` only. |
| `KIT-06` | **Preparation Issues** — Separate issue reporting | `Q-P2-03` / `API-KDS-02` | `[Flag Issue]` modal: select affected item/order, issue type, reason; `OPEN` issue badge on ticket; `[Resolve Issue]` | Blocks `[Mark Ready]` on affected item while `OPEN`. |
| `KIT-07` | **Ready Orders & Items (`READY`)** — Pass visibility | `FR-010`, `Q-P2-06` | Shows ready items awaiting waiter collection and *"Being collected by [Waiter]"* status | Kitchen has **zero** `Mark Served` controls. |
| `KIT-08` | **Connectivity & Recovery** — Reconnect & conflict handling | `SUP-OPS-001` | Sticky top `RECONNECTING` / `OFFLINE` banner + automatic HTTP queue reload on reconnect | Never shows optimistic success if server rejects transition (`409`). |

