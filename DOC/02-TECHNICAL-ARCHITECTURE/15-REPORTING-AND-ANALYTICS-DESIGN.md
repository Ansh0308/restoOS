# Reporting and Analytics Design — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Timezone Default:** `Asia/Kolkata` (configurable per `restaurant_profiles.timezone`)  
**Last Updated:** 2026-12-02  

---

## 1. Reporting Strategy
All MVP analytics run directly against PostgreSQL using indexed aggregate queries (no separate data warehouse). Every report displays the selected date range, timezone, and metric definition.

## 2. Core Owner Metrics & Formulas

| Metric ID | Metric Name | Source & Formula | Excluded Records |
|---|---|---|---|
| `RPT-01` | **Gross Order Value** | `SUM(orders.subtotal)` before discounts | `REJECTED`, `CANCELLED` |
| `RPT-02` | **Net Sales** | `SUM(bills.total_amount - bills.tax_amount)` for settled/valid bills | `SETTLED_ZERO`, `REFUNDED` |
| `RPT-03` | **Verified Collected Payments** | `SUM(payment_attempts.amount)` where `status = 'SUCCESSFUL'` | `PENDING`, `FAILED`, `EXPIRED` |
| `RPT-04` | **Outstanding Balances** | `SUM(bills.total_amount)` where `status IN ('OPEN','PAYMENT_PENDING')` | `PAID`, `SETTLED_ZERO` |
| `RPT-05` | **Total Refunds** | `SUM(refunds.amount)` where `status = 'PROCESSED'` | `FAILED` |
| `RPT-06` | **Total / Served / Cancelled Orders** | `COUNT(orders.id)` grouped by `status` | None (all recorded) |
| `RPT-07` | **Average Order Value (AOV)** | `Net Sales / COUNT(distinct valid non-cancelled orders)` | `REJECTED`, `CANCELLED` |
| `RPT-08` | **Top / Least Popular Items** | `SUM(order_items.quantity)` & `SUM(line_total)` grouped by `menu_item_id` | `REJECTED`, `CANCELLED` items |
| `RPT-09` | **Category Performance** | `SUM(order_items.line_total)` grouped by `menu_categories.id` | `REJECTED`, `CANCELLED` |
| `RPT-10` | **Peak Ordering Hours** | `COUNT(orders.id)` & `SUM(subtotal)` grouped by `EXTRACT(HOUR FROM placed_at AT TIME ZONE tz)` | `REJECTED`, `CANCELLED` |
| `RPT-11` | **Avg Prep & Service Times** | `AVG(READY.occurred_at - ACCEPTED.occurred_at)` & `AVG(SERVED.occurred_at - READY.occurred_at)` | Orders missing timestamps |
| `RPT-12` | **Waiter Call Response Time** | `AVG(resolved_at - created_at)` on `service_requests` | Unresolved |
| `RPT-13` | **Payment Method Breakdown** | `SUM(amount)` & `COUNT` grouped by `payment_attempts.method` (`RAZORPAY`, `CASH`, `CARD_TERMINAL`) | Non-successful |
| `RPT-14` | **Rejection / Cancellation Reasons** | `COUNT` grouped by `order_status_events.reason` | Normal orders |
| `RPT-15` | **Phase 3 ERP Metrics** *(Deferred)* | Estimated ingredient usage, wastage, and *estimated* food cost/contribution margin (clearly labelled estimated) | Pre-Phase 3 |

