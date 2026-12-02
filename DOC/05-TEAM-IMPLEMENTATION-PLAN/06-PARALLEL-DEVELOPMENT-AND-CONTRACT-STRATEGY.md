# Parallel Development and Contract Strategy — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Contract-First Parallelism
To let Ansh, Bhavin, and Trith work simultaneously inside one Java modular monolith without microservices:
- **Shared Contracts Defined in `EXEC-01` (`T-01.2`):** Java service interfaces (`MenuReadContract`, `SessionReadContract`, `OrderContract`, `BillingOrderContract`, `PaymentGateway`) and Spring domain event records (`OrderPlacedEvent`, `OrderStatusChangedEvent`, `ItemReadyEvent`, `DeliveryClaimedEvent`, `ServiceRequestEvent`, `BillPaidEvent`, `SessionRevokedEvent`).
- **No Inter-Module HTTP:** Modules communicate strictly via Java interfaces and Spring events inside the monolith.

## 2. Controlled Test Doubles & Mocks

| Mock / Double | Contract Simulated | Owner | Used By / Where Permitted | Replacement & Gate |
|---|---|---|---|---|
| `FakeMenuReadService` | `MenuReadContract` | Ansh | `dining`/`ordering` unit & slice tests in `EXEC-02`–`03` | Replaced by Bhavin's `menu` module at `GATE-02` / `GATE-03`. |
| `SyntheticOrderFixtureSource` | `OrderContract` | Bhavin | `kitchen`/`service` unit & UI tests in `EXEC-03`–`04` | Replaced by Ansh's `ordering` module at `GATE-04`. |
| `FakeBillingOrderReader` | `BillingOrderContract` | Trith | `billing` `BigDecimal` tests in `EXEC-03` | Replaced by real `Order` snapshots at `GATE-03` / `GATE-04`. |
| `MockPaymentGateway` | `PaymentGateway` | Trith | All dev/test/CI runs in `EXEC-01`–`06` | Active in `test`/`mock` profile only; `RazorpayPaymentGateway` used in `razorpay-test`/`prod` (`GATE-05-MVP`). |

*Rule:* Mocks are `@Profile("test")` or test-source-only—never active in production configuration.

