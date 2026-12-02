# PostgreSQL Database Design — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Database Engine:** PostgreSQL 16 LTS / 17 (`DEC-002`)  
**Migration Strategy:** Flyway (`flyway-database-postgresql`) — *No SQL migration files created in Phase 02*  
**Last Updated:** 2026-12-02  

---

## 1. Identifier, Money & Timestamp Standards

- **Primary Keys (`ADR-002`):** `BIGINT GENERATED ALWAYS AS IDENTITY` for compact, fast B-tree joins and foreign keys. Entities exposed in URLs/QR/APIs also carry a `UUID` `public_id` (`NOT NULL UNIQUE`) to prevent sequential enumeration.
- **Monetary Values (`DEC-011`):** `NUMERIC(12,2)` mapped strictly to Java `BigDecimal` (`scale = 2`, `RoundingMode.HALF_UP` or configured rule). Floating-point types (`REAL`, `DOUBLE PRECISION`) are **prohibited**.
- **Timestamps:** `TIMESTAMPTZ` (stored in UTC; converted to `restaurant_profiles.timezone`, default `Asia/Kolkata`, for UI and reporting).

---

## 2. Critical PostgreSQL Constraints & Partial Unique Indexes

| Constraint / Index | Table | Definition / Rule | Business Invariant Protected |
|---|---|---|---|
| `uq_table_one_active_session` | `table_sessions` | `UNIQUE (dining_table_id) WHERE status IN ('OPEN', 'BILL_REQUESTED')` | **One active dining session per table** (`DEC-009`) |
| `uq_session_one_active_customer` | `customer_sessions` | `UNIQUE (table_session_id) WHERE status = 'ACTIVE'` | **One active ordering customer per table**; blocks auto-takeover (`DEC-009`) |
| `uq_table_one_active_qr` | `table_qr_identities` | `UNIQUE (dining_table_id) WHERE is_active = TRUE` | One active permanent QR token per table (`FR-002`) |
| `uq_order_number` | `orders` | `UNIQUE (order_number)` | Unique human-readable order reference (`FR-007`) |
| `uq_order_idempotency` | `orders` | `UNIQUE (table_session_id, idempotency_key)` | Prevents duplicate orders on network retries (`SUP-ORD-001`) |
| `uq_delivery_claim_item_active` | `delivery_claim_items` | `UNIQUE (order_item_id) WHERE status = 'CLAIMED'` | Prevents two waiters claiming the same ready `OrderItem` while supporting partial readiness (`Q-P2-06`) |
| `uq_payment_gateway_order` | `payment_attempts` | `UNIQUE (gateway_order_id) WHERE gateway_order_id IS NOT NULL` | 1:1 mapping to Razorpay order ID |
| `uq_payment_gateway_txn` | `payment_attempts` | `UNIQUE (gateway_payment_id) WHERE gateway_payment_id IS NOT NULL` | Prevents duplicate capture of same Razorpay payment (`FR-020`) |
| `uq_webhook_event_id` | `webhook_events` | `UNIQUE (provider, provider_event_id)` | Idempotent Razorpay webhook processing (`FR-020`) |
| `chk_money_non_negative` | `orders`, `bills`, `payment_attempts`, `refunds` | `CHECK (amount >= 0)` / `CHECK (quantity > 0)` | Prevents negative quantities or corrupted totals |

---

## 3. Concurrency, Locking & Historical Integrity

- **Optimistic Locking (`version BIGINT NOT NULL DEFAULT 0`):** Enforced via JPA `@Version` on `table_sessions`, `orders`, `order_items`, `service_requests`, `bills`, and `payment_attempts`. Prevents two waiters from marking the same `OrderItem` `SERVED` or resolving the same `ServiceRequest` twice (`DEC-015`).
- **Deletion Policy:** Financial and operational tables (`orders`, `order_items`, `order_status_events`, `bills`, `payment_attempts`, `refunds`, `webhook_events`, `audit_events`) are **never hard-deleted** (`ON DELETE RESTRICT`). Menu items/tables use soft deactivation (`is_active = FALSE` / `archived_at`).
- **Transaction Boundaries:** Order placement (`orders` + `order_items` + `order_status_events` + `bill` recalculation), Razorpay webhook verification (`webhook_events` + `payment_attempts` + `bills`), and session closure (`table_sessions` + `customer_sessions` revocation) execute inside single ACID transactions.

