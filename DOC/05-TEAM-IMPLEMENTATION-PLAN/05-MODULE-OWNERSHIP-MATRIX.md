# Module Ownership Matrix — RestoOS

**Document Status:** `DRAFT` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

| Module (`com.restoos.*`) | Primary Owner | Secondary Reviewer | Owned Entities / Tables | Owned UI / APIs |
|---|---|---|---|---|
| `configuration` & `shared` | **Trith** (`conf`), **Ansh** (`shared`) | **Bhavin** | `V1__init.sql` | Health, Exception handler, Contracts |
| `audit` | **Ansh** (core) / **Bhavin** (`OWN-18`) | **Trith** | `AuditEvent` / `audit_events` | `AuditService`, `OWN-18` |
| `identity` | **Trith** | **Ansh** | `StaffUser` / `staff_users` | `API-AUTH-01`, `OWN-09`, `OWN-10` |
| `restaurant` | **Trith** | **Bhavin** | `RestaurantProfile` / `restaurant_profiles` | `OWN-19` |
| `tablemanagement` | **Bhavin** | **Trith** | `DiningArea`, `DiningTable`, `TableQrIdentity` | `OWN-07`, `OWN-08`, ZXing QR |
| `menu` | **Bhavin** | **Ansh** | `MenuCategory`, `MenuItem`, `ModifierGroup/Option` | `OWN-03`–`06`, `MenuReadContract` |
| `dining` | **Ansh** | **Trith** | `TableSession`, `CustomerSession` | `CUS-01`, `CUS-11`, `WTR-07`, `API-SES-*` |
| `ordering` | **Ansh** | **Bhavin** | `Order`, `OrderItem`, `OrderStatusEvent` | `CUS-02`–`06`, `API-ORD-*` |
| `kitchen` | **Bhavin** | **Ansh** | `PreparationIssue` / `preparation_issues` | `KIT-01`–`08`, `API-KDS-*` |
| `service` | **Bhavin** | **Trith** | `DeliveryClaim`, `DeliveryClaimItem`, `ServiceRequest` | `WTR-01`–`06`, `CUS-07`, `API-WTR-*`, `API-SR-*` |
| `notification` | **Ansh** | **Bhavin** | *(In-process STOMP)* | `/topic/*`, `AFTER_COMMIT` |
| `billing` | **Trith** | **Ansh** | `Bill`, `BillLine` | `CUS-08`, `OWN-12`, `OWN-20`, `API-BIL-01` |
| `payment` | **Trith** | **Bhavin** | `PaymentAttempt`, `WebhookEvent`, `Refund` | `CUS-09`, `10`, `OWN-13`, `14`, `API-PAY-*` |
| `reporting` | **Ansh** (`OWN-01`, `15`–`17`), **Trith** (`OWN-02`) | **Bhavin** | *(Indexed PG queries)* | `RPT-01`–`14`, Chart.js |
| `erp.inventory` & `erp.recipes` | **Ansh** *(Phase 3)* | **Bhavin** | `InventoryItem`, `Recipe*`, `Stock*` | Phase 3 ERP |
| `erp.purchasing` | **Bhavin** *(Phase 3)* | **Trith** | `Vendor`, `PurchaseOrder*`, `GoodsReceipt*` | Phase 3 ERP |
| `erp.expenses` & `erp.staffshifts` | **Trith** *(Phase 3)* | **Ansh** | `Expense`, `CashSession`, `StaffShift` | Phase 3 ERP |

