# Content and Brand Requirements — RestoOS

**Document Status:** `REVIEW REQUIRED` *(Updated with Owner Decisions Q-001–Q-010)*  
**Last Updated:** 2026-12-02  

---

## 1. Confirmed Brand & Regional Defaults
- **Product Name:** RestoOS (`CONFIRMED`)
- **Tagline:** The Operating System for Modern Restaurants (`CONFIRMED`)
- **Visual Design System:** Logo, colour palette, typography, and component library are **not yet approved** (UI/UX design phase).
- **Regional Defaults (`DEC-007`):** Currency `INR (₹)`, Timezone `Asia/Kolkata`, Initial Language `English` (Gujarati and Hindi may be considered later).
- **Demo / Dev Data (`DEC-017`):** Because no real pilot restaurant is confirmed, all development, test, and academic demo menus/taxes/restaurants must be **clearly labelled fictional / illustrative**.

---

## 2. Content & Asset Ownership Matrix

| Content / Asset | Supplied / Approved By | Notes & Constraints |
|---|---|---|
| **RestoOS Product Logo & Icon** | Product Owner / Designer | Used on login, staff headers, and QR footer. |
| **Restaurant Logo, Name, Contact Info, Hours** | Restaurant Owner | Configured per single-restaurant deployment (`FR-001`). |
| **Menu Categories, Names, Descriptions, INR Prices** | Restaurant Owner / Manager | Snapshotted at order time (`BigDecimal` / `NUMERIC`). |
| **Food Photography & Allergen Flags** | Restaurant Owner | Validated uploads; allergen flags are *restaurant-supplied*. |
| **Tax, Service Charge, Discount & Rounding Labels** | Owner / Accountant | Configurable policies; real GST rules confirmed pre-launch (`Q-PRE-01`). |
| **Refund, Cancellation & Privacy Notices** | Restaurant Owner / Legal | Confirmed before commercial deployment (`Q-PRE-01`). |
| **Customer & Staff UI Wording** | Product Team (Owner-approved) | Clear, plain English aligned to the 5-state order lifecycle. |

---

## 3. Standard Customer-Facing Order Status Wording (5-State Model)

| Internal Status | Customer-Facing Label |
|---|---|
| `PLACED` | Order received — waiting for kitchen confirmation |
| `ACCEPTED` | Restaurant accepted your order |
| `PREPARING` | Your food is being prepared |
| `READY` | Your order is ready for service |
| `SERVED` | Order served to your table |
| `REJECTED` / `CANCELLED` | Order cancelled — reason and payment/refund info shown where applicable |

*Note:* `OUT_FOR_DELIVERY`, `COMPLETED`, and `ON_HOLD` are **not** used in customer-facing order status wording (`DEC-012`).
