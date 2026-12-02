# Interaction, Motion and Real-Time Guidelines — RestoOS

**Document Status:** `PROPOSED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Real-Time STOMP UX Rules
- **Confirmed Backend Truth Only:** Never show optimistic `PAID` or optimistic `SERVED` states before server confirmation.
- **Event Feedback:**
  - *New Order / Call:* Non-disruptive toast + badge increment + optional sound chime (with explicit `[Sound On/Off]` toggle; note browser autoplay requires one user click before audio plays).
  - *Item Ready / Claimed / Served / Payment Verified:* In-place DOM update without full-page reload; duplicate or out-of-order STOMP frames ignored via `version`/timestamp check.
  - *Connection Lost:* Sticky top amber/red banner (`RECONNECTING` / `OFFLINE`), disabling risky actions until STOMP reconnects and automatic HTTP GET state refresh completes.
  - *Session Revoked:* Immediate redirect/view swap to `CUS-11` (*"This table session is no longer available..."*).

## 2. Purposeful Motion & Reduced Motion
- **Timings:** `120ms` button/press feedback, `200ms` modal/drawer/toast transitions (`cubic-bezier(0.2, 0, 0, 1)`). Zero decorative bounce or card-entrance animations.
- **KDS & Waiter Priority:** Instant state swaps (`0ms` decorative delay) so rush-hour taps feel immediate.
- **`prefers-reduced-motion: reduce`:** Disables all non-essential transitions; app remains 100% functional.

