# Architecture Decision Records (ADRs) — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| ADR ID | Decision | Status | Alternatives Considered | Rationale & Trade-Offs |
|---|---|---|---|---|
| `ADR-001` | **Java 21 LTS + Spring Boot Modular Monolith + Thymeleaf** | `ACCEPTED` | Separate React/Vue SPA; Microservices | Meets mandatory Java OOAD requirement, preserves single-JAR simplicity and ACID transactions, and avoids dual-build SPA overhead (`DEC-001`, `DEC-006`). |
| `ADR-002` | **PostgreSQL with `BIGINT` (`Identity`/Sequence) or `UUID` PKs & `NUMERIC(12,2)` Money** | `PROPOSED` | `UUID` everywhere vs. `BIGINT` surrogate PK + public `UUID` | **Recommendation:** Use `BIGINT GENERATED ALWAYS AS IDENTITY` internal PKs for compact B-tree joins/indexes, plus `UUID` public external identifiers where exposed in URLs/APIs, and `NUMERIC(12,2)` mapped to Java `BigDecimal` for all money (`DEC-002`, `DEC-011`). |
| `ADR-003` | **PostgreSQL Partial Unique Indexes for Single Active `TableSession` & Customer Credential** | `PROPOSED` | Application-level locking only | Enforces `1 OPEN session per table` and `1 ACTIVE customer credential per session` atomically at the DB level (`Q-P2-01`). |
| `ADR-004` | **Two-Factor Table Entry: Permanent QR Token + 15-Min Single-Use `HMAC-SHA256` Join Code (`Q-P2-01`, `Q-P2-05`)** | `ACCEPTED` | QR-only access; Plain SHA-256; Customer OTP/login | Plain SHA-256 is weak against offline brute-force on a 6-char code. Server-keyed `HMAC-SHA256(pepper, sessionId:code)` + 15m TTL + max 5 attempts + single-use consumption prevents hijacking while keeping zero customer registration. |
| `ADR-005` | **5-State Order Lifecycle + Item-Level `OrderItemStatus` Derivation (`Q-P2-03`)** | `ACCEPTED` / `PROPOSED` | 6th `ON_HOLD` state; Order-only status | Keeps main lifecycle at `PLACED→ACCEPTED→PREPARING→READY→SERVED` (`DEC-012`); models prep issues as a separate `PreparationIssue` entity; derives `Order` `READY`/`SERVED` strictly from active `OrderItem`s. |
| `ADR-006` | **Mandatory Item-Level `DeliveryClaim` + `DeliveryClaimItem` + `@Version` (`Q-P2-04`, `Q-P2-06`)** | `ACCEPTED` | Order-level-only claim; Mandatory table assignment | Order-level claim blocks partial-readiness pickup by a second waiter. `DeliveryClaim` + `DeliveryClaimItem` with partial UQ `(order_item_id) WHERE status = 'CLAIMED'` + `@Version` supports partial readiness and prevents duplicate collection/serving without adding a 6th order state. |
| `ADR-007` | **In-Process WebSocket/STOMP + `@TransactionalEventListener(AFTER_COMMIT)` + Full State Reload on Reconnect** | `PROPOSED` | External RabbitMQ/Redis/Kafka broker | Zero extra infrastructure for single-restaurant deployment; PostgreSQL remains source of truth; failed DB transactions never emit STOMP events; clients resync via HTTP/GET on reconnect. |
| `ADR-008` | **Provider-Agnostic `PaymentGateway` Interface (`RazorpayPaymentGateway` + `MockPaymentGateway`)** | `ACCEPTED` | Direct Razorpay SDK calls in services | Isolates tests with `MockPaymentGateway`, enforces raw-body HMAC verification, and isolates dynamic QR vs. Checkout fallback (`Q-P2-02`, `DEC-010`). |
| `ADR-009` | **Bill-Version Guard (`version` / `payable_hash`) During Active Razorpay Payment** | `PROPOSED` | Unchecked concurrent order + pay | Prevents paying a stale bill amount if a new order is placed or item cancelled while a Razorpay payment attempt is `INITIATED`/`PENDING`. |
| `ADR-010` | **Local File Storage Abstraction for Menu Images (dev/single-node) with Path & MIME Validation** | `PROPOSED` | Cloud S3 in MVP | Avoids external cloud dependency in single-restaurant MVP while keeping storage behind a `MediaStorage` interface for future S3 migration. |

