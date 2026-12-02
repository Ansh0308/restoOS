**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

**RESTAURANT OPERATIONS** 

# **ERP & QR-Based Ordering Platform** 

_Problem Statement, Proposed Solution, Scope & Functional Requirements_ 

A unified system connecting customers, waiters, kitchen staff, and restaurant owners. 

Document type: Product concept / problem statement and solution Version: 1.0 Prepared: 24 November 2026 Status: Initial proposal — assumptions require restaurant-owner validation 

Working project document  •  Version 1.0  •  1 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

## **Document purpose and how to use it** 

This document describes the business problem, proposed product, main users, workflows, functional requirements, system boundaries, and an implementation roadmap for a restaurant operations ERP with QR-based ordering. It is intended to align the restaurant owner, project team, designer, and developers before detailed UI/UX design and implementation begin. 

The document is deliberately technology-neutral in its requirements. A technical architecture is proposed later, but the final stack, payment provider, tax rules, printer requirements, and operating policies must be confirmed with the restaurant before development. 

**Important scope note** This proposal expands a basic read-only QR menu into an order-to-service platform. Customers can place orders and pay; kitchen and waiter teams process them; owners manage operations and review reports. 

### **Document conventions** 

- Must: required for the first usable release or a stated business rule. 

- Should: important, but may be scheduled after the core release. 

- Could: optional enhancement. 

- Proposed: a recommendation that must be confirmed with the restaurant owner. 

- Out of scope: intentionally excluded from the initial release. 

## **1. Executive summary** 

Restaurants often manage dining-room orders through a combination of printed menus, verbal communication, handwritten notes, billing counters, and separate payment methods. When the restaurant becomes busy, this creates avoidable delays: a waiter may mishear an order, the kitchen may not receive it immediately, the customer may not know whether food is being prepared, and the owner may not have a clear view of sales or item performance. 

The proposed Restaurant Operations ERP brings these activities into one connected system. Each table has a QR code. A customer scans it using a phone, opens a table-specific digital menu, adds items, submits an order, tracks progress, calls a waiter, and pays through a supported QR/payment flow. The order appears in the owner dashboard, kitchen display, and waiter interface in real time. Kitchen staff accept and prepare items, mark them ready, and waiters deliver them to the correct table. The owner sees live operations and business reports such as total sales, order volume, best-selling items, peak hours, payment status, and staff/service performance. 

The system is intended to reduce order communication errors, improve table service, make order status visible, speed up payment, and give the owner reliable operational information. It is not just a customer menu: it is a workflow platform for the restaurant floor, kitchen, payments, and management. 

**Core promise** One order entered once, visible to the right people, updated through preparation and delivery, and captured in the restaurant’s operational records. 

## **2. Background and problem statement** 

### **2.1 Current restaurant workflow** 

In a typical dine-in workflow, a customer asks for a menu, chooses items, and tells a waiter what they want. The waiter writes the order or remembers it, then passes it to the kitchen. The kitchen prepares the food and may call the waiter when it is ready. The waiter carries it to the table. After the meal, the customer asks for the bill and pays by cash, card, or a QR code displayed at the counter or table. The owner may later review sales through a billing tool, spreadsheet, or manual calculation. 

Each handoff depends on people communicating correctly. During busy periods, orders can be delayed, changed incorrectly, sent to the wrong table, or missed. A customer may need to call a waiter just to ask for an update. The owner may know total revenue but still lack useful answers about which items sell best, when the kitchen is overloaded, how long orders take, or which items are frequently cancelled. 

Working project document  •  Version 1.0  •  2 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

### **2.2 Key problems** 

|**Problem area**|**What happens today**|**Business impact**|
|---|---|---|
|Order capture|Orders are spoken, handwritten, or entered in separate<br>tools.|Misheard items, missing modifiers, duplicate entry, and rework.|
|Order handoff|Waiters manually carry order details to the kitchen.|Kitchen receives orders late or with incomplete information.|
|Table identification|Staff may rely on memory, paper slips, or verbal table<br>numbers.|Food can be delivered to the wrong table.|
|Order visibility|Customers have little visibility after placing an order.|Repeated questions to waiters and lower customer confidence.|
|Waiter assistance|Customers must get a staff member’s attention.|Service requests can be missed during peak periods.|
|Kitchen coordination|Kitchen staff use verbal calls or paper tickets.|Poor prioritisation and unclear order ownership.|
|Payments|Payment may happen through a shared QR or at the<br>counter.|Payment may be hard to match to the correct bill or table.|
|Owner reporting|Sales and item performance may be reviewed manually.|Slow decisions and limited visibility into restaurant performance.|
|Stock and purchasing|Ingredients and purchases may be recorded separately<br>or not at all.|Stock-outs, wastage, and weak cost visibility.|



### **2.3 Formal problem statement** 

The restaurant lacks a single, reliable system that connects table-based customer ordering, kitchen preparation, waiter service, payment reconciliation, and owner-level reporting. Orders and service requests can move through disconnected manual steps, making it difficult to track each order from placement to delivery, associate payments with the correct table and bill, coordinate kitchen and floor staff, and understand business performance from consistent data. 

The project will address this problem by designing and implementing a restaurant ERP with QR-based ordering and a shared order lifecycle. The system will provide role-specific interfaces for customers, kitchen staff, waiters, and owners while maintaining one central source of truth for tables, orders, items, payments, and operational events. 

## **3. Vision, goals, and success measures** 

### **3.1 Product vision** 

To make dine-in service more organised and transparent by connecting every table, order, kitchen station, waiter, payment, and management report in one easy-to-use platform. 

### **3.2 Business goals** 

- Reduce manual order taking and repeated order entry. 

- Send customer orders to the correct kitchen queue immediately after successful submission. 

- Give kitchen and waiters a shared, current view of order status and table location. 

- Allow customers to call a waiter without leaving the digital ordering page. 

- Make supported QR payments traceable to the correct order or bill. 

- Give owners live operational visibility and useful sales/product reports. 

- Create a foundation for inventory, purchasing, staff, and multi-branch operations. 

### **3.3 Proposed success measures** 

The values below are proposed targets for pilot measurement, not guaranteed outcomes. Establish a baseline at the restaurant before deciding final targets. 

|**Measure**|**How it is measured**|**Initial proposed target**|
|---|---|---|
|Order delivery to kitchen|Time from customer order submission to kitchen display.|95% of orders visible within 3 seconds under normal<br>connectivity.|



Working project document  •  Version 1.0  •  3 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

|Order status freshness|Time from staff status update to customer/waiter/owner<br>screens.|95% of updates visible within 3 seconds.|
|---|---|---|
|Order-to-table accuracy|Orders delivered to the intended table.|At least 99% during a monitored pilot.|
|Payment reconciliation|Successful online payments matched to the correct bill.|100% of gateway-confirmed payments reconciled;<br>exceptions flagged.|
|Digital order adoption|Eligible dine-in orders placed through QR.|Target set after a 2–4 week baseline.|
|Order preparation time|Time between accepted and ready status.|Measured by item/category and compared over time.|
|Owner report consistency|Dashboard totals compared with order/payment ledger.|Totals reconcile with source records.|



## **4. Product scope** 

### **4.1 First release — core dine-in ordering and service** 

- Restaurant setup, menu, categories, item prices, item availability, modifiers, and table management. 

- Unique QR code for each table, opening a table-specific customer ordering page. 

- Customer menu browsing, cart, order notes, order submission, and order tracking. 

- Real-time order visibility for owner/manager, kitchen, and waiter interfaces. 

- Kitchen accept/start/ready actions and item-level preparation where needed. 

- Waiter view organised by table, waiter assignment, delivery status, and table service requests. 

- Customer call-waiter request and staff acknowledgement/resolution. 

- Bill calculation, taxes/charges as configured, QR payment integration, and payment status reconciliation. 

- Owner dashboard with live orders, sales summary, best-selling items, peak periods, and payment/order reports. 

- Role-based access, audit trail, notifications, and basic operational settings. 

### **4.2 Full ERP capabilities — planned expansion** 

|**Module**|**Capabilities**|**Suggested stage**|
|---|---|---|
|Inventory and ingredients|Ingredient stock, units, recipe/BOM mapping, stock movements, low-stock alerts,<br>wastage, stock adjustments.|After core order operations are<br>stable.|
|Purchasing and vendors|Vendor directory, purchase orders, goods received, supplier invoices/records,<br>purchase history.|Next operations phase.|
|Recipe costing|Ingredient cost per recipe, theoretical food cost, margin estimates, menu<br>profitability.|After inventory and recipe data<br>are reliable.|
|Expenses and cash<br>management|Expense entries, cash drawer/open-close, payment-method summary, refund<br>records.|After billing/payment controls.|
|Staff and shifts|Staff profiles, roles, shift schedules, attendance or shift start/end, performance<br>summaries.|Later phase.|
|Promotions and loyalty|Discount codes, offers, loyalty points, customer opt-in profiles.|Optional growth phase.|
|Multi-branch management|Branch-level menus, inventory, staff, consolidated reporting, branch comparisons.|Only if the business requires<br>multiple locations.|
|Accounting/export<br>integrations|Exportable sales/tax summaries and integration with an accounting system.|Based on owner/accountant<br>requirements.|



### **4.3 Out of scope for the first release** 

- Full payroll processing and statutory HR management. 

- Full accounting/general ledger replacement. 

- Delivery fleet tracking and third-party delivery marketplace integration. 

- Predictive demand forecasting or AI-based menu recommendations. 

- Complex franchise management and enterprise procurement workflows. 

- Offline payment processing. The system may provide a controlled fallback for recording cash or manually verified payments, but it must not claim an online QR payment succeeded without provider confirmation. 

Working project document  •  Version 1.0  •  4 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

## **5. Users, roles, and permissions** 

|**Role**|**Main purpose**|**Typical permissions**|
|---|---|---|
|Customer|Use the QR menu at a particular table.|View menu; add items; submit order; see own table session/order status; call waiter;<br>view bill; start payment; view payment result.|
|Waiter|Manage floor service and customer<br>requests.|View assigned/all permitted tables; see order details; acknowledge waiter calls;<br>accept table service tasks; mark items delivered/served; request bill help.|
|Kitchen staff|Prepare orders.|View kitchen queue; accept/start preparation; update item/order status; mark items<br>ready; flag unavailable items or preparation issues.|
|Owner|Control the restaurant and see<br>business performance.|Manage settings, menu, tables, staff access, taxes/charges, reports, payments, and<br>operational overrides.|
|Manager|Run daily operations on behalf of<br>owner.|Manage orders, tables, staff assignments, item availability, shift operations, and<br>approved reports; restricted from sensitive owner settings where configured.|
|Cashier (optional role)|Handle counter and payment tasks.|View bills, record permitted payment methods, confirm cash/card terminal<br>payments, process approved refunds, close bills.|
|Platform administrator<br>(only for hosted SaaS)|Support the software platform, not<br>restaurant operations.|Manage tenant deployment/support metadata; no routine access to restaurant<br>transaction content unless explicitly authorised.|



**Permission principle** Each role sees only the actions and data required for its job. A kitchen user should not change menu prices or view owner profit reports; a waiter should not edit payment gateway settings. 

## **6. End-to-end user workflows** 

### **6.1 Customer scans the table QR and places an order** 

**1.** The customer scans the QR code placed on the table using the phone camera. 

**2.** The QR opens the restaurant web app and identifies the restaurant and table using a secure, non-guessable table token. 

**3.** The customer sees the menu, categories, prices, photos, descriptions, dietary/allergen notes supplied by the restaurant, and item availability. 

**4.** The customer selects items, chooses available modifiers (for example size or add-ons), adds quantities, and enters optional notes. 

**5.** The customer reviews the cart, table identity, subtotal, taxes/charges, and total before confirming. 

**6.** The server creates the order with a unique order number and records the table, items, prices at order time, and customer session reference. 

**7.** The order appears in owner, kitchen, and waiter interfaces. The customer sees an order confirmation and live status. 

### **6.2 Kitchen accepts and completes the order** 

**1.** A new order appears in the kitchen display with order number, table, time placed, items, modifiers, and notes. 

**2.** Kitchen staff review the ticket and accept it. If the kitchen cannot fulfil the order, staff mark the affected item unavailable or request an authorised cancellation/replacement workflow. 

**3.** The kitchen marks items as preparing/in progress, then ready when preparation is complete. 

**4.** The waiter interface receives the ready notification and shows the table that needs service. 

**5.** The waiter collects the items and marks them delivered/served. The customer sees a status such as “Your order is on its way” only when the waiter explicitly marks it as out for delivery, followed by “Served” when delivered. 

### **6.3 Waiter sees orders by table** 

The waiter screen groups active work by table rather than showing only one long unstructured list. A table card can show new orders, ready items, pending deliveries, customer requests, bill/payment state, elapsed time, and the assigned waiter. Waiters can filter by section, status, or assigned tables. 

Working project document  •  Version 1.0  •  5 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

### **6.4 Customer calls a waiter** 

**1.** The customer taps “Call waiter” on the table ordering page and selects a request type such as assistance, water/cutlery, question, or bill request. 

**2.** The platform creates a service request connected to the restaurant, table, and active table session. 

**3.** Waiter/manager screens display the request with a timestamp and acknowledgement action. 

**4.** A staff member acknowledges the request, attends the table, and marks it resolved. Duplicate taps should be rate-limited or grouped to avoid alert spam. 

**5.** The customer sees that the request was received and, where supported, that staff acknowledged it. 

### **6.5 Customer pays through QR** 

**1.** The customer opens the bill/payment page from the table session or requests the bill from the waiter. 

**2.** The system calculates the amount due from accepted order items and configured taxes/charges/discounts. 

**3.** The payment service creates a payment request for that exact bill and amount. A dynamic QR or payment link is displayed through the selected payment provider. 

**4.** The customer completes payment in the supported payment app or checkout flow. 

**5.** The backend verifies payment through a trusted provider callback/webhook or server-side status check. The browser’s “paid” screen alone is not proof of payment. 

**6.** The payment is matched to the bill using provider transaction ID, internal payment ID, amount, currency, and idempotency controls. 

**7.** The bill is marked paid only after verified success. Failed, pending, expired, duplicated, or mismatched payments remain clearly visible for reconciliation. 

**Payment safety rule** A printed static UPI QR may be offered as a manual fallback only if the restaurant accepts manual reconciliation. The system must not automatically mark a bill paid just because a customer says they paid or uploads a screenshot. 

### **6.6 Owner monitors daily operations** 

The owner opens the dashboard and sees live order counts, orders waiting in the kitchen, ready orders awaiting delivery, open tables, waiter requests, sales so far, paid/unpaid bills, and item availability. At the end of the day, the owner can review revenue by time period, top-selling items, category performance, order volume, average order value, payment methods, cancellations, and service timings. 

## **7. Main product modules** 

### **7.1 Customer QR ordering web app** 

- Table-aware landing page and menu browsing. 

- Category and item search/filtering. 

- Item options, modifiers, quantity, special instructions, and cart. 

- Order confirmation, active order tracking, and order history for the current table session. 

- Call waiter, request bill, and payment entry points. 

- Responsive design for mobile browsers; no app installation required for the core journey. 

### **7.2 Order management** 

- Central order creation and order number generation. 

- Order item snapshots preserve name, price, tax, and modifiers as they were when ordered. 

- Order-level and item-level statuses. 

- Cancellation, rejection, unavailable item, and refund workflows with reason and actor. 

- Real-time fan-out to owner, kitchen, and waiter views. 

- Audit events for important order changes. 

### **7.3 Kitchen Display System (KDS)** 

- Live incoming order queue, sorted by priority/time and station if configured. 

Working project document  •  Version 1.0  •  6 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

- Clear table and order number, item quantity, modifiers, notes, and elapsed time. 

- Accept, start, ready, and issue actions. 

- Item-level preparation status for orders with items prepared at different times. 

- Optional kitchen station routing (hot kitchen, beverage, dessert) in a later iteration. 

- Sound/visual alerts with acknowledgement and reconnect handling. 

### **7.4 Waiter / floor operations** 

- Table grid or floor list showing active orders and service requests. 

- Ready-to-serve queue with table and item details. 

- Waiter assignment and reassignment by authorised users. 

- Mark out-for-delivery and served/delivered. 

- Acknowledge and resolve customer calls. 

- Open bill/payment status and table status. 

### **7.5 Owner and manager dashboard** 

- Live operational overview and key alerts. 

- Menu/category/item CRUD, availability toggles, photos, and prices. 

- Table/floor management and QR generation/revocation. 

- Staff accounts, roles, permissions, and waiter assignment. 

- Tax, service charge, discount, payment, and receipt settings. 

- Sales, item, category, payment, cancellation, and service reports. 

- Export reports to CSV or spreadsheet; restrict sensitive financial views. 

### **7.6 Billing and payments** 

- Bill generation from orders associated with a table/session. 

- Support configured taxes, service charges, discounts, rounding, and tips if required by the restaurant. 

- Dynamic QR/payment link through a payment provider where supported. 

- Webhook verification, transaction references, retries, reconciliation, refunds, and payment audit. 

- Cash/card/other payment method recording for cashier-managed payments. 

- Partial payment or split bill only if confirmed as a first-release business requirement. 

### **7.7 Menu, table, and restaurant setup** 

- Restaurant profile, opening hours, contact details, logo, and brand settings. 

- Categories, items, photos, descriptions, variants, add-ons, availability, and item-level preparation notes. 

- Tables, table codes, dining areas, table status, and QR lifecycle. 

- Tax and charge configuration by restaurant rules. 

- Menu schedule or day-part menu as a later enhancement. 

### **7.8 Inventory and purchasing (full ERP expansion)** 

- Ingredient master with units of measure and conversion rules. 

- Recipe/BOM mapping from menu item to ingredient quantities. 

- Stock receiving, consumption, wastage, returns, and manual adjustments. 

- Reorder thresholds and low-stock alerts. 

- Vendor records and purchase orders. 

- Actual food cost and menu margin reports after source data is reliable. 

### **7.9 Staff and operational administration (full ERP expansion)** 

- Staff records and role assignments. 

- Shift planning and duty assignment. 

- Shift start/end and handover notes if required. 

- Operational logs for overrides, refunds, discounts, and stock adjustments. 

- Performance reporting using fair, clearly defined measures. 

### **7.10 Reports and analytics** 

- Sales by day/week/month and custom period. 

- Best-selling and least-selling items by quantity and revenue. 

Working project document  •  Version 1.0  •  7 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

- Category performance and average order value. 

- Order volume by hour/day and peak periods. 

- Preparation and service time by order/category. 

- Payment success, failure, pending, refund, and method breakdown. 

- Cancellation and item unavailability analysis. 

- Inventory usage, wastage, and purchasing reports when inventory is enabled. 

## **8. Order lifecycle and status definitions** 

The system must use a defined status model so that the customer, kitchen, waiter, and owner do not interpret the same order differently. Order-level and item-level statuses should be supported because a single order may contain items that become ready at different times. 

|**Status**|**Meaning**|**Who normally changes it**|
|---|---|---|
|PLACED|Customer submitted the order; it is recorded and awaiting restaurant<br>acceptance.|System/customer submission|
|ACCEPTED|Restaurant accepted the order for preparation.|Kitchen or authorised manager|
|PREPARING|Kitchen has started preparation.|Kitchen|
|READY|All relevant items are ready for collection/service, or an individual item is<br>ready.|Kitchen|
|OUT_FOR_DELIVERY|Waiter has collected the ready item/order and is taking it to the table.|Waiter|
|SERVED|Food has been delivered to the table.|Waiter|
|COMPLETED|Order service is finished and the order is closed according to restaurant rules.|System/authorised staff|
|REJECTED|Restaurant cannot accept the order; reason must be captured.|Kitchen/manager|
|CANCELLED|Order or item was cancelled under the permitted cancellation policy.|Authorised customer/staff/system rule|
|ON_HOLD|Order is paused due to a service, stock, or operational issue.|Authorised staff|



### **8.1 Customer-facing status language** 

|**Internal status**|**Customer-facing text**|
|---|---|
|PLACED|Order received|
|ACCEPTED|Restaurant accepted your order|
|PREPARING|Your order is being prepared|
|READY|Your order is ready|
|OUT_FOR_DELIVERY|Your order is on its way|
|SERVED|Order delivered to your table|
|CANCELLED / REJECTED|Order cancelled — reason and refund/payment information shown where applicable|



### **8.2 Status rules** 

- Only authorised roles may update each status; customer screens are read-only for kitchen and service statuses. 

- Every state change records who changed it, when, and any reason or note. 

- The system prevents invalid transitions, such as marking an unaccepted order served. 

- If only one item is ready, show that item as ready rather than misleading the customer that the entire order is ready. 

- If an order is rejected or cancelled after payment, create a refund/reconciliation task; do not silently erase the payment record. 

- A network reconnect must not duplicate an order or repeat a payment action. 

Working project document  •  Version 1.0  •  8 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

## **9. Functional requirements** 

The following initial requirement IDs are proposed for product planning and traceability. They are not yet linked to an existing codebase or formal test suite. Priorities: P0 = required for the first usable dine-in release; P1 = important ERP capability; P2 = later enhancement. 

|**ID**|**Requirement**|**Priority**|
|---|---|---|
|FR-001|The system shall allow an owner/manager to create and configure a restaurant profile.|P0|
|FR-002|The system shall allow authorised staff to create tables and assign each table a unique QR identity.|P0|
|FR-003|The customer QR page shall identify the restaurant and table without asking the customer to install an application.|P0|
|FR-004|The system shall display the current published menu, categories, item descriptions, prices, options, and availability.|P0|
|FR-005|The customer shall be able to add, update, and remove items in a cart before submitting an order.|P0|
|FR-006|The system shall validate item availability and prices again when an order is submitted.|P0|
|FR-007|The system shall create a unique order number and preserve an order-time snapshot of item names, prices, modifiers, and<br>applicable charges.|P0|
|FR-008|The system shall associate every dine-in order with a valid restaurant, table, and table session.|P0|
|FR-009|New orders shall appear in the authorised owner, kitchen, and waiter interfaces in near real time.|P0|
|FR-010|Kitchen staff shall be able to accept, start, pause/hold where permitted, and mark orders or items ready.|P0|
|FR-011|The waiter interface shall group active orders and service tasks by table.|P0|
|FR-012|Waiters shall be able to mark ready items as out for delivery and served/delivered.|P0|
|FR-013|Customers shall be able to see order confirmation and current order status for their table session.|P0|
|FR-014|Customers shall be able to submit a waiter-call request linked to their table.|P0|
|FR-015|Waiters/managers shall be able to acknowledge and resolve waiter-call requests.|P0|
|FR-016|The system shall notify relevant staff when a new order, ready item, or waiter request arrives.|P0|
|FR-017|The system shall calculate a bill from the relevant table/session orders and configured charges.|P0|
|FR-018|The system shall initiate supported QR payments through a configured payment provider.|P0|
|FR-019|The system shall verify online payment status through trusted server-side provider evidence.|P0|
|FR-020|The system shall reconcile a payment to the correct bill and prevent duplicate payment processing.|P0|
|FR-021|Authorised staff shall be able to record cash or other offline payment methods with an audit record.|P0|
|FR-022|The owner dashboard shall show current orders, open tables, sales summary, payment state, and operational alerts.|P0|
|FR-023|The owner shall be able to manage menu categories, items, images, prices, modifiers, and availability.|P0|
|FR-024|The owner/manager shall be able to manage staff accounts, roles, and access permissions.|P0|
|FR-025|The system shall provide reports for sales, order count, top-selling items, category performance, and peak periods.|P0|
|FR-026|The system shall retain an audit history for important changes to orders, payments, menu, users, and settings.|P0|
|FR-027|The system shall support order and item cancellation with a reason and appropriate payment/refund handling.|P0|
|FR-028|The system shall provide an authorised manual recovery path when a network or payment-provider issue occurs.|P0|
|FR-029|The system should support item-level kitchen preparation and partial readiness.|P1|
|FR-030|The system should support floor sections, kitchen stations, and waiter assignments.|P1|
|FR-031|The system should support configurable discounts, coupons, service charges, and tips if approved by the owner.|P1|
|FR-032|The system should support inventory items, units, stock movements, and low-stock alerts.|P1|
|FR-033|The system should support recipe/BOM mapping from menu items to ingredients.|P1|
|FR-034|The system should support vendor records and purchase orders.|P1|



Working project document  •  Version 1.0  •  9 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

|FR-035|The system should report estimated ingredient usage, wastage, and food cost where reliable recipe data exists.|P1|
|---|---|---|
|FR-036|The system could support shifts, staff attendance, and shift handover records.|P2|
|FR-037|The system could support multiple branches under one owner account.|P2|
|FR-038|The system could support loyalty, promotions, and opted-in customer profiles.|P2|
|FR-039|The system could export reports for accounting and tax workflows.|P2|
|FR-040|The system could support takeaway/delivery order channels after dine-in workflows are stable.|P2|



## **10. Business rules and operational policies** 

|**Area**|**Proposed rule**|
|---|---|
|QR/table identity|Each QR identifies one restaurant and table. Tokens should be non-guessable and revocable. A QR is not proof of customer<br>identity.|
|Table session|A table can have an active dining session. The restaurant must define how sessions open, close, and handle a new party while<br>an old bill remains unpaid.|
|Order acceptance|An order is not assumed accepted merely because it was submitted. It remains placed/pending until kitchen or authorised staff<br>accepts it.|
|Price snapshots|Prices and tax/charge values are snapshotted at order submission so later menu edits do not rewrite past orders.|
|Item availability|An unavailable item cannot be newly ordered. If availability changes after submission, staff must use a controlled<br>substitution/cancellation process.|
|Customer changes|The restaurant must define whether a customer can edit/cancel before acceptance and when staff approval is required.|
|Kitchen authority|Kitchen staff update preparation states; they do not change bill totals or payment status.|
|Waiter authority|Waiters update delivery/service states and service requests; they do not edit historical item prices.|
|Owner overrides|Overrides such as discounts, cancellations, refunds, and manual payment confirmation require permission, reason,<br>timestamp, and audit log.|
|Payment truth|A payment is successful only when verified by the payment provider or an authorised manual payment workflow.|
|Refunds|Refunds are separate financial events linked to the original payment and bill. They do not delete the original payment.|
|Tips/split bills|These are optional and need explicit owner confirmation before inclusion in the first release.|
|Order closure|The restaurant must define whether an order closes when all items are served, when the bill is paid, or only after both conditions<br>are satisfied.|



## **11. Owner dashboard and analytics** 

### **11.1 Live operations dashboard** 

- Active orders by status: placed, accepted, preparing, ready, and out for delivery. 

- Orders waiting too long in each stage, using configurable warning thresholds. 

- Open tables, occupied tables, bill requested, and tables awaiting payment. 

- Waiter calls waiting for acknowledgement or resolution. 

- Payment totals split into paid, pending, failed, refunded, and manually recorded. 

### **11.2 Business reports** 

|**Report**|**Key information**|**Owner question answered**|
|---|---|---|
|Sales summary|Gross sales, discounts, taxes/charges, refunds, net collected,<br>and outstanding bills.|How much did the restaurant sell and collect?|



Working project document  •  Version 1.0  •  10 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

|Top-selling items|Quantity sold and revenue by menu item for a selected period.|Which items are ordered most often?|
|---|---|---|
|Category performance|Orders, quantities, and revenue by category.|Which menu categories perform best?|
|Peak hours|Order count and sales grouped by hour/day.|When is the restaurant busiest?|
|Average order value|Net sales divided by valid completed/paid orders using a stated<br>definition.|What is the average spend per order?|
|Order timing|Time from placed to accepted, accepted to ready, ready to<br>served.|Where are service delays happening?|
|Cancellations|Cancelled items/orders, reasons, time, and actor.|What is causing order loss?|
|Payment reconciliation|Provider transactions, payment method,<br>successful/failed/pending/refunded states.|Do payments match bills?|
|Staff/service view|Assigned orders, waiter requests, and service timings, with<br>context.|Where can service operations improve?|
|Inventory and wastage|Stock on hand, consumption estimates, stock adjustments, and<br>waste.|Which ingredients need attention?|



### **11.3 Reporting definitions** 

The owner and project team must agree on definitions before reports are treated as financial truth. For example, “sales” may mean order value before discounts, net sales after discounts, or money actually collected. “Best-selling” may be ranked by quantity, revenue, or contribution margin. Every report must show the selected period, timezone, filters, and calculation definition. 

## **12. High-level data model** 

The initial database should use a relational model so orders, order items, tables, bills, payments, and audit events can be reconciled. The following is a conceptual entity list, not a final database schema. 

|**Entity**|**Purpose / key relationships**|
|---|---|
|Restaurant|Restaurant profile, timezone, currency, tax/charge settings, operating status.|
|User / StaffProfile|Login identity, role, permissions, staff profile, assigned sections.|
|DiningArea / Table|Restaurant floor section, table number/name, QR token reference, table status.|
|TableSession|A party’s active table session, opened/closed timestamps, session status.|
|MenuCategory / MenuItem|Published menu structure, descriptions, prices, item status, images.|
|ModifierGroup / ModifierOption|Item variants, add-ons, required/optional selections, price adjustments.|
|Order / OrderItem|Order header, table/session, order number, status, item snapshots, quantities, notes.|
|OrderStatusEvent|Append-only timeline of status changes, actor, timestamp, and reason.|
|ServiceRequest|Waiter call, request category, table/session, status, acknowledgement, resolution.|
|Bill / BillLine|Bill total, item references/snapshots, discounts, taxes, charges, rounding, due amount.|
|Payment / PaymentEvent|Payment attempt, provider reference, amount, status, webhook verification, refund linkage.|
|InventoryItem / StockMovement|Ingredient master, unit, received/consumed/wasted/adjusted stock movements.|
|Recipe / RecipeIngredient|Menu-item recipe and ingredient quantities for costing/stock deduction.|
|Vendor / PurchaseOrder /<br>GoodsReceipt|Supplier, ordered quantity/cost, received items, purchase history.|
|AuditLog|Who performed a sensitive action, what changed, when, and why.|
|Notification|In-app/push/sound notification event and delivery/acknowledgement status.|



Working project document  •  Version 1.0  •  11 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

### **12.1 Data integrity principles** 

- All restaurant-owned records are scoped to the correct restaurant/tenant. 

- Order and bill line items preserve snapshots of descriptions, prices, and taxes at transaction time. 

- Payment and refund events are retained; financial history is not overwritten to make the dashboard look correct. 

- Important status changes are recorded as events, not only as a mutable status field. 

- Use database transactions for creating an order and its items, creating bills, and recording verified payments. 

- Use idempotency keys for customer order submission and payment callbacks to prevent duplicates. 

## **13. Proposed technical solution and architecture** 

### **13.1 Application surfaces** 

|**Surface**|**Typical device**|**Primary users**|
|---|---|---|
|Customer QR web app / PWA|Customer mobile phone browser|Dine-in customers|
|Waiter dashboard|Phone or tablet|Waiters and floor staff|
|Kitchen Display System|Kitchen tablet, touch display, or monitor|Kitchen staff|
|Owner/manager dashboard|Desktop, laptop, or tablet|Owner and managers|
|Admin/settings area|Desktop or tablet|Owner/authorised managers|



### **13.2 Logical architecture** 

- Frontend applications: responsive role-based web interfaces. The customer flow should be optimised for mobile; kitchen and waiter flows should use large, readable, touch-friendly controls. 

- Backend API: central business layer for menu, tables, orders, bills, payments, roles, reports, and audit records. 

- Relational database: stores restaurant configuration and transactional records. 

- Real-time layer: WebSockets or server-sent events to push order, service-request, and payment-status changes to connected screens. 

- Payment integration adapter: communicates with the selected payment provider and verifies server-side callbacks. 

- Notification adapter: in-app alerts and optional sound/push notifications; external messaging can be added later. 

- Reporting layer: aggregates transactional data into owner-facing reports without changing source transactions. 

- Optional background worker: handles delayed notifications, report aggregation, retries, and inventory calculations. 

### **13.3 Recommended implementation approach** 

For the first version, a modular monolith is recommended: one well-structured backend application with clear modules for orders, menu, tables, payments, staff, reports, and inventory. This is simpler to build, test, deploy, and support than starting with many microservices. The real-time gateway and background worker can be separate processes if the selected stack requires them, while sharing the same business rules and database. 

Recommended baseline technologies are a TypeScript web frontend, a TypeScript/Node API, PostgreSQL, and a WebSocketbased real-time channel. These are recommendations only; the project should select the final stack based on the developer’s experience, hosting constraints, and any existing restaurant software that must be integrated. 

### **13.4 Deployment model** 

A practical initial deployment model is one reusable codebase with an isolated restaurant deployment and database/configuration for each restaurant. This reduces cross-restaurant data-isolation complexity and makes ownership and backup boundaries clear. If a central multi-tenant SaaS is later required, it should be designed as a deliberate architecture change with tenant isolation, billing, support access, and operational controls. 

## **14. Non-functional requirements** 

**Area Requirement** 

Working project document  •  Version 1.0  •  12 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

|Performance|Menu and table pages should load quickly on ordinary mobile networks. Proposed initial target: common menu views under 3<br>seconds on a representative connection; validate in pilot.|
|---|---|
|Real-time updates|Order/status/service events should appear on connected authorised screens within a few seconds under normal connectivity.|
|Availability|The system should define business-hour availability and a recovery procedure for internet, database, or provider outages.|
|Reliability|Order creation and payment reconciliation must be transaction-safe and idempotent; duplicate submissions must not create<br>duplicate orders/charges.|
|Security|Use HTTPS, secure password/session handling, role-based access, input validation, rate limiting, secret management, and<br>secure QR tokens.|
|Privacy|Collect only information needed for order/service/payment workflows. Avoid collecting customer identity unless required by the<br>restaurant’s process.|
|Auditability|Record sensitive actions such as payment changes, refunds, discounts, cancellations, role changes, and manual overrides.|
|Usability|Customer checkout should be simple on mobile. Kitchen/waiter interfaces should minimise taps and make table/order identity<br>obvious.|
|Accessibility|Use readable contrast, clear status text/icons, keyboard support where relevant, and large touch targets.|
|Maintainability|Use documented modules, tests, environment separation, database backups, and clear deployment instructions.|
|Scalability|Support the expected number of tables, orders, and connected staff devices for the target restaurant; size infrastructure after<br>discovery.|
|Observability|Log operational errors and payment callbacks safely without storing secrets or unnecessary personal/payment data.|



## **15. Security, payment, and failure handling** 

### **15.1 Security controls** 

- Every staff route and API action must enforce authentication and role/restaurant permissions on the server, not only hide buttons in the UI. 

- QR tokens must be non-sequential, scoped to a restaurant/table, revocable, and protected against guessing or reuse outside the intended session policy. 

- Validate menu item IDs, quantities, modifiers, price, availability, and table session on the server. Never trust the customer browser to calculate the final bill. 

- Use HTTPS for all customer/staff traffic and secure cookie/session configuration. 

- Protect login, waiter-call, order-submit, and payment endpoints with suitable rate limits and abuse controls. 

- Keep payment provider secrets on the backend. Never collect or store UPI PINs, card CVVs, or banking passwords. 

- Log privileged changes and require a reason for refunds, manual payment marking, discounts, and order overrides. 

### **15.2 Failure scenarios and expected behaviour** 

|**Scenario**|**Expected behaviour**|
|---|---|
|Customer network drops after tapping<br>submit|Show submission state and allow safe status re-check. Use an idempotency key so retry does not create a<br>duplicate order.|
|Kitchen screen disconnects|Reconnect and reload the active queue from the server; do not rely only on missed socket messages.|
|Payment is pending|Keep bill unpaid/pending until verified. Provide a status refresh and staff reconciliation view.|
|Payment webhook arrives twice|Process idempotently; do not double-count or duplicate receipts.|
|Payment succeeds but browser closes|Server-side payment event updates the bill; reopening the table page shows the verified result.|
|Item becomes unavailable after order<br>placement|Notify staff, then use an authorised item cancellation/substitution and refund/adjustment flow.|
|Kitchen rejects an order|Record reason, notify waiter/owner/customer as configured, and trigger payment adjustment/refund handling if<br>necessary.|
|QR is damaged or table changes|Owner/manager can regenerate or revoke the QR; old tokens should stop working according to policy.|
|Owner changes menu price|New orders use the new price; existing order/bill snapshots retain the original agreed price.|



Working project document  •  Version 1.0  •  13 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

## **16. Acceptance criteria for the first release** 

**1.** An owner can create a restaurant profile, menu, categories, items, tables, and unique table QR codes. 

**2.** Scanning a table QR opens the correct restaurant and table menu on a mobile browser. 

**3.** A customer can create a cart, submit an order, and receive a unique order number and confirmation. 

**4.** A submitted order appears in owner, kitchen, and waiter interfaces without manual re-entry. 

**5.** Kitchen staff can accept an order, mark it preparing, and mark it ready. 

**6.** Waiters can see ready work organised by table, mark an order out for delivery, and mark it served. 

**7.** Customer order status updates reflect the actual server-side order lifecycle. 

**8.** A customer can call a waiter, and staff can acknowledge and resolve the request. 

**9.** A bill is calculated from server-side order snapshots and configured charges. 

**10.** A QR payment can be initiated, verified through the selected provider, and reconciled to the correct bill; failed/pending states remain visible. 

**11.** Cash or other permitted offline payments can be recorded only by authorised staff and are auditable. 

**12.** The owner can see live operational information and reports for sales, best-selling items, peak periods, order status, and payment status. 

**13.** Role permissions are enforced by the backend and tested for customer, waiter, kitchen, manager, and owner roles. 

**14.** Important order/payment/menu/user actions are recorded with actor and timestamp. 

**15.** Duplicate order submissions and duplicate payment callbacks do not create duplicate records or totals. 

**16.** The system has a documented recovery procedure for network loss and payment-provider delays. 

## **17. Phased implementation roadmap** 

The roadmap is a proposed sequence. The restaurant owner should confirm which modules are needed for the first deployment and which can be deferred. 

|**Stage**|**Focus**|**Main deliverables / exit condition**|
|---|---|---|
|Phase 0 — Discovery|Understand the restaurant<br>operation.|Confirm table count/layout, menu structure, kitchen stations, roles, taxes/charges, payment<br>provider, network, printer needs, reports, and policies.|
|Phase 1 — Foundation|Project setup, authentication,<br>restaurant configuration.|Staff roles, restaurant profile, base database, audit approach, environment/deployment plan.|
|Phase 2 — Menu, tables, QR|Menu and floor setup.|Owner menu CRUD, item availability, table management, unique QR generation/revocation.|
|Phase 3 — Customer<br>ordering|Customer web journey.|QR scan, table session, menu, cart, order submit, server-side order validation, confirmation.|
|Phase 4 — Kitchen and<br>waiter|Order lifecycle and real-time<br>operations.|Kitchen display, order acceptance/preparation/ready, waiter table view, delivery states, waiter<br>calls.|
|Phase 5 — Billing and<br>payment|Bill and payment lifecycle.|Bill calculation, provider integration, dynamic QR/payment link, webhook verification,<br>reconciliation, cash recording.|
|Phase 6 — Owner dashboard|Live overview and reporting.|Live order board, sales metrics, top items, category/peak-hour reports, payment/order exports.|
|Phase 7 — Inventory and<br>purchasing|Restaurant back-office ERP.|Ingredients, recipes, stock movements, wastage, vendors, purchase orders, low-stock alerts.|
|Phase 8 — Pilot and<br>hardening|Operational testing and rollout.|Realistic pilot, staff training, load/reconnect tests, payment reconciliation tests, backup/restore,<br>handover.|
|Phase 9 — Advanced<br>features|Growth.|Shifts, loyalty, multi-branch, accounting exports, takeaway/delivery, advanced analytics as<br>required.|



## **18. Risks and mitigations** 

|**Risk**<br>**Potential impact**<br>**Mitigation**|
|---|



Working project document  •  Version 1.0  •  14 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

|Unreliable restaurant Wi-Fi|Orders or status updates appear delayed.|Test actual coverage; reconnect from server state; provide staff fallback<br>workflow.|
|---|---|---|
|Kitchen staff do not use the display<br>consistently|Statuses become inaccurate and waiter coordination<br>breaks.|Use simple large controls, training, visible queue ownership, and<br>operational SOPs.|
|Payment callback delays or failures|Customer payment and bill state disagree.|Use provider verification, pending state, idempotent webhooks, and<br>reconciliation tools.|
|Wrong table QR or QR sharing|Order goes to an unintended table.|Unique table token, visible table confirmation, token revocation, staff-<br>assisted correction.|
|Menu or stock is not kept current|Customers order unavailable items.|Easy availability controls and clear responsibility for menu updates.|
|Incorrect tax/charge configuration|Bills are wrong.|Confirm tax rules with owner/accountant; store effective configuration<br>and test sample bills.|
|Scope becomes too broad|Core ordering takes too long to launch.|Prioritise the dine-in order lifecycle; phase inventory, HR, loyalty, and<br>multi-branch features.|
|Reports use unclear definitions|Owner makes decisions from misleading numbers.|Document formulas, time range, payment/cancellation handling, and<br>reconcile against source transactions.|
|Staff access is over-permissive|Financial or operational actions are misused.|Least privilege, role tests, audit logs, and owner-controlled permissions.|



## **19. Assumptions and decisions to confirm with the restaurant** 

The following questions must be answered during discovery. Until they are confirmed, treat the related design choices as assumptions rather than final requirements. 

|**Topic**|**Question to confirm**|
|---|---|
|Restaurant format|Is this one restaurant, a cafe, a quick-service restaurant, or a full-service dine-in restaurant? Does it have one kitchen or<br>multiple stations?|
|Tables and sections|How many tables are there? Are there indoor/outdoor sections, private rooms, or table combinations?|
|Ordering policy|Can customers order multiple times from one table? Can they add items after the first order? Can they edit/cancel an order<br>after submission?|
|Kitchen workflow|Does the kitchen accept each order manually? Does it need item-level statuses or multiple kitchen stations?|
|Waiter workflow|Are tables assigned to waiters? Can any waiter serve any table? Who resolves waiter calls?|
|Customer identity|Should customers order as guests, enter a phone number, or use OTP? Is any customer profile or loyalty feature needed?|
|Billing|Are taxes, service charges, discounts, tips, split bills, or partial payments required? What rules does the restaurant follow?|
|Payment provider|Which payment provider or QR method does the restaurant already use? Is automated payment confirmation required?|
|Receipts and printers|Is a kitchen printer, bill printer, or customer receipt required, or are screens sufficient?|
|Inventory|Should the first release deduct ingredients automatically from recipes, or should stock management be a later phase?|
|Owner reports|Which reports are essential daily: sales, item ranking, category sales, peak time, staff performance, stock, or profit?|
|Hardware and internet|What devices will kitchen and waiters use? Is Wi-Fi reliable across the restaurant? Is a backup connection needed?|
|Deployment model|Should each restaurant have a separate deployment and database, or is a shared multi-restaurant SaaS expected?|
|Operations|Who updates prices/availability, closes tables, handles refunds, reconciles payments, and reviews daily reports?|



## **20. Recommended MVP boundary** 

To avoid trying to build every ERP feature at once, the first release should prove the complete dine-in lifecycle before inventory, purchasing, staff scheduling, loyalty, and multi-branch features are added. 

**Recommended first release** Restaurant setup + menu + tables/QR + customer cart/order + kitchen queue + waiter table view + waiter call + bill/QR payment + owner live dashboard and core reports. 

Working project document  •  Version 1.0  •  15 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

A release is not ready just because each screen exists. It is ready when a test order can be followed end-to-end: scan QR, place order, kitchen accepts and prepares, waiter delivers, customer sees the status, payment is verified and reconciled, and the owner’s sales/reporting view reflects the transaction correctly. 

## **21. Glossary** 

|**Term**|**Meaning**|
|---|---|
|QR table code|A QR code that opens the customer ordering page for a specific restaurant table.|
|Table session|The active dining period for a party at a table, used to associate orders and bills.|
|Order|A customer request containing one or more menu items.|
|Order item|A line within an order, including quantity, modifiers, notes, and price snapshot.|
|KDS|Kitchen Display System: the screen used by kitchen staff to receive and update preparation work.|
|Waiter call / service request|A request from a customer table for staff assistance.|
|Bill|The amount payable for one or more orders associated with a table/session.|
|Dynamic payment QR|A QR/payment request generated for a specific amount or bill through a supported provider.|
|Webhook|A server-to-server event sent by a payment provider to report a payment status change.|
|Idempotency|A control that makes repeated requests produce one logical order/payment result rather than duplicates.|
|Recipe / BOM|The ingredient quantities associated with preparing one menu item.|
|Stock movement|A recorded increase, decrease, or adjustment of ingredient inventory.|



## **22. Conclusion** 

The proposed Restaurant Operations ERP is designed to connect customer ordering, kitchen preparation, waiter service, bill payment, and owner reporting in one shared workflow. QR ordering reduces the need for manual order capture, real-time updates make work visible to the right staff, waiter calls provide a structured service channel, and verified payment records help reconcile each bill. Owner analytics turn daily transactions into information that can support menu and operational decisions. 

The recommended implementation strategy is to first deliver and validate the end-to-end dine-in order lifecycle. Inventory, purchasing, staff scheduling, accounting exports, loyalty, and multi-branch capabilities can then be added in controlled stages based on the restaurant’s actual needs. Before detailed design begins, the project team should complete the discovery questions in Section 19 and agree on the first-release acceptance criteria. 

## **Appendix A — Suggested first discovery meeting agenda** 

**1.** Walk through a normal customer visit from seating to payment. 

**2.** Observe how orders move from waiter to kitchen and back to the table. 

**3.** Identify table layout, kitchen stations, staff roles, and peak-hour bottlenecks. 

**4.** Review one real menu and identify modifiers, unavailable items, and price rules. 

**5.** Review the current bill format, tax/charge rules, and accepted payment methods. 

**6.** Confirm whether dynamic QR payment verification is required and which provider can support it. 

**7.** Agree the owner’s most important daily reports. 

**8.** Confirm devices, Wi-Fi coverage, printer requirements, and fallback procedures. 

**9.** Prioritise features into first release versus later ERP phases. 

## **Appendix B — First-release demo scenario** 

A practical acceptance demonstration should use one test table and a small test menu: 

Working project document  •  Version 1.0  •  16 

**RESTAURANT OPERATIONS ERP  |  PROBLEM STATEMENT & SOLUTION** 

**1.** Owner creates Table 05, adds a few menu items, and generates the table QR. 

**2.** Customer scans Table 05 QR, selects two items and one modifier, and submits the order. 

**3.** Owner dashboard shows the new order and Table 05 status. 

**4.** Kitchen display receives the ticket, accepts it, marks it preparing, and then ready. 

**5.** Waiter screen shows Table 05 in the ready queue; waiter marks the order out for delivery and served. 

**6.** Customer page updates each status and shows the waiter-call option. 

**7.** Customer calls the waiter; waiter acknowledges and resolves the request. 

**8.** Customer opens the bill and completes a test payment through the configured payment provider, or the cashier records a clearly labelled test/manual payment. 

**9.** The owner dashboard updates sales and payment reports, and the transaction can be traced to the original order and bill. 

Working project document  •  Version 1.0  •  17 

