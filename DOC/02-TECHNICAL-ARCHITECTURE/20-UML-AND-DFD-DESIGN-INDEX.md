# UML and DFD Design Index — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

> **Revision Note:** These 21 diagrams represent the **revised Phase 02 Java 21 + PostgreSQL + Razorpay + 5-State Order + Single-Customer Session + Generalised Waiter architecture**. Original academic diagrams in `DOC/Restaurant_ERP_SRS.md` and `DOC/Restaurant_ERP_OOAD_Report.md` are preserved untouched.  
> **Validation Limitation:** PlantUML/Mermaid CLI rendering tools are not installed in this environment; syntax was manually reviewed and will be rendered in an environment with PlantUML/Mermaid support.

---

## Revised 21-Diagram Suite

| # | Diagram ID | Name & Purpose | Source File | Reqs | OOAD Concepts |
|---|---|---|---|---|---|
| 1 | `DIAG-01` | **Use Case Diagram** (Single-customer join, KDS, generalised waiter, Razorpay, admin) | [use-case-diagram.puml](./DIAGRAMS/UML/use-case-diagram.puml) | `FR-001`–`031` | Actors, system boundary, `«include»`/`«extend»` |
| 2 | `DIAG-02` | **Domain Class Diagram** (Conceptual entities & relationships) | [domain-class-diagram.puml](./DIAGRAMS/UML/domain-class-diagram.puml) | `FR-001`–`029` | Composition, association, multiplicity |
| 3 | `DIAG-03` | **Detailed Java Design Class Diagram** (`PaymentGateway`, `@Version`, snapshots) | [design-class-diagram.puml](./DIAGRAMS/UML/design-class-diagram.puml) | `FR-001`–`029`, `SUP-*` | Interface realization, polymorphism, encapsulation |
| 4 | `DIAG-04` | **Customer QR & Order Sequence** (QR + Join code, idempotency, snapshots) | [customer-order-sequence.puml](./DIAGRAMS/SEQUENCES/customer-order-sequence.puml) | `FR-003`–`009`, `SUP-SEC-002` | Lifelines, alt fragments, ACID tx |
| 5 | `DIAG-05` | **Kitchen Order Processing Sequence** (Explicit accept, item prep, prep issue) | [kitchen-sequence.puml](./DIAGRAMS/SEQUENCES/kitchen-sequence.puml) | `FR-010`, `FR-029`, `Q-P2-03` | Message passing, guards |
| 6 | `DIAG-06` | **Waiter Delivery Sequence** (Generalised dashboard, optional claim, `READY`→`SERVED`) | [waiter-delivery-sequence.puml](./DIAGRAMS/SEQUENCES/waiter-delivery-sequence.puml) | `FR-011`–`012`, `SUP-OPS-002` | Optimistic lock concurrency |
| 7 | `DIAG-07` | **Waiter Call Sequence** (Rate-limited call, ack, resolve) | [waiter-call-sequence.puml](./DIAGRAMS/SEQUENCES/waiter-call-sequence.puml) | `FR-014`–`016` | Async notification |
| 8 | `DIAG-08` | **Razorpay Payment Sequence** (`bill_version` lock, server order create) | [razorpay-payment-sequence.puml](./DIAGRAMS/SEQUENCES/razorpay-payment-sequence.puml) | `FR-017`–`018`, `ADR-009` | External gateway boundary |
| 9 | `DIAG-09` | **Payment Webhook Verification Sequence** (Raw HMAC, idempotency, `PAID`) | [webhook-verification-sequence.puml](./DIAGRAMS/SEQUENCES/webhook-verification-sequence.puml) | `FR-019`–`020`, `SUP-PAY-001` | Idempotency, signature verification |
| 10 | `DIAG-10` | **Cancellation & Refund Sequence** (Pre-accept customer vs. post-accept staff + refund) | [cancellation-refund-sequence.puml](./DIAGRAMS/SEQUENCES/cancellation-refund-sequence.puml) | `FR-027` | Compensation & audit |
| 11 | `DIAG-11` | **Customer Session Recovery Sequence** (Staff revokes old device & issues new join code) | [session-recovery-sequence.puml](./DIAGRAMS/SEQUENCES/session-recovery-sequence.puml) | `SUP-SEC-002`, `Q-P2-01` | Credential revocation |
| 12 | `DIAG-12` | **Complete Ordering Activity Diagram** (5-state flow, Razorpay, session close) | [complete-ordering-activity.mmd](./DIAGRAMS/UML/complete-ordering-activity.mmd) | `FR-003`–`021` | Swimlanes, decision/merge |
| 13 | `DIAG-13` | **Order State Machine** (`PLACED→ACCEPTED→PREPARING→READY→SERVED` + exceptions) | [order-state-machine.puml](./DIAGRAMS/STATE-MACHINES/order-state-machine.puml) | `FR-010`, `FR-012`, `DEC-012` | States, guards, transitions |
| 14 | `DIAG-14` | **Order Item State Machine** (`FR-029` item-level lifecycle) | [order-item-state-machine.puml](./DIAGRAMS/STATE-MACHINES/order-item-state-machine.puml) | `FR-029` | Item-level state derivation |
| 15 | `DIAG-15` | **Dining Session State Machine** (`OPEN→BILL_REQUESTED→CLOSED`) | [session-state-machine.puml](./DIAGRAMS/STATE-MACHINES/session-state-machine.puml) | `FR-008`, `BR-QR-03` | Guarded closure |
| 16 | `DIAG-16` | **Payment State Machine** (`INITIATED→PENDING→SUCCESSFUL/FAILED/EXPIRED→REFUNDED`) | [payment-state-machine.puml](./DIAGRAMS/STATE-MACHINES/payment-state-machine.puml) | `FR-018`–`020`, `FR-027` | Financial state isolation |
| 17 | `DIAG-17` | **Component Diagram** (Modular Monolith + PostgreSQL + Razorpay) | [container-architecture.mmd](./DIAGRAMS/ARCHITECTURE/container-architecture.mmd) | `NFR-MAINT-01` | Component boundaries |
| 18 | `DIAG-18` | **Deployment Diagram** (Single-restaurant Java 21 + PostgreSQL + Docker + HTTPS) | [system-context.mmd](./DIAGRAMS/ARCHITECTURE/system-context.mmd) | `DEC-001`–`003`, `DEC-008` | Execution nodes |
| 19 | `DIAG-19` | **Package Diagram** (Acyclic `com.restoos.*` modules) | [module-dependencies.mmd](./DIAGRAMS/ARCHITECTURE/module-dependencies.mmd) | `NFR-MAINT-01` | High cohesion, low coupling |
| 20 | `DIAG-20` | **DFD Level 0 (Context)** (Balanced with Level 1) | [dfd-level-0-and-1.mmd](./DIAGRAMS/DFD/dfd-level-0-and-1.mmd) | `FR-001`–`028` | External entities, data flows |
| 21 | `DIAG-21` | **DFD Level 1** (Processes 1.0–7.0 + Data Stores D1–D7 incl. Audit) | [dfd-level-0-and-1.mmd](./DIAGRAMS/DFD/dfd-level-0-and-1.mmd) | `FR-001`–`028` | Balanced data stores |

