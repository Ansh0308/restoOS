OBJECT-ORIENTED ANALYSIS AND DESIGN  |  PROJECT REPORT 

# Software Requirements Specification 

## **QR-Based Restaurant Ordering and Management System** 

## **Contents** 

1. Introduction 

2. Overall description 

3. External interface requirements 

4. Functional requirements 

5. Non-functional requirements 

6. Business rules and data requirements 

7. System architecture and design 

8. UML and DFD diagrams (12 figures) 

9. Three-phase implementation roadmap 

10. Acceptance criteria and verification 

11. Risks, assumptions and limitations 

12. Glossary and references 

## **1. Introduction** 

### **1.1 Purpose** 

This SRS defines the requirements for a restaurant ERP that connects customer ordering, kitchen preparation, waiter service, billing, verified payments and owner reporting. It provides a common specification for developers, testers, restaurant staff and stakeholders. 

### **1.2 Problem statement** 

Manual menus, verbal orders, paper tickets and disconnected payment records cause communication errors, delays, incorrect table deliveries and weak operational visibility. The proposed system provides one central record of each order from submission to service and payment. 

|**Problem area**|**What happens today**|**Business impact**|
|---|---|---|
|Order capture|Orders are spoken, handwritten, or<br>entered in separate tools.|Misheard items, missing modifiers,<br>duplicate entry, and rework.|
|Order handoff|Waiters manually carry order details<br>to the kitchen.|Kitchen receives orders late or with<br>incomplete information.|
|Table identification|Staff may rely on memory, paper<br>slips, or verbal table numbers.|Food can be delivered to the wrong<br>table.|
|Order visibility|Customers have little visibility after<br>placing an order.|Repeated questions to waiters and<br>lower customer confidence.|
|Waiter assistance|Customers must get a staff<br>member’s attention.|Service requests can be missed<br>during peak periods.|
|Kitchen coordination|Kitchen staff use verbal calls or<br>paper tickets.|Poor prioritisation and unclear order<br>ownership.|
|Payments|Payment may happen through a<br>shared QR or at the counter.|Payment may be hard to match to<br>the correct bill or table.|
|Owner reporting|Sales and item performance may be<br>reviewed manually.|Slow decisions and limited visibility<br>into restaurant performance.|
|Stock and purchasing|Ingredients and purchases may be<br>recorded separately or not at all.|Stock-outs, wastage, and weak cost<br>visibility.|



### **1.3 Scope** 

The first usable release covers dine-in QR ordering, menu and table administration, staff access, kitchen and waiter workflows, service requests, billing, payment reconciliation and core reports. Later ERP expansion includes ingredients, recipes, purchasing, wastage, expenses, cash management and staff shifts. Loyalty, multi-branch and takeaway/delivery remain optional. Full payroll, general ledger replacement, delivery fleet tracking and AI forecasting are excluded. 

### **1.4 Objectives** 

Reduce repeated data entry, improve table accuracy and service visibility, match payments to bills and enable reliable management decisions. Pilot targets are proposed, not measured outcomes. 

|**Measure**|**How it is measured**|**Initial proposed target**|
|---|---|---|
|Order delivery to kitchen|Time from customer order<br>submission to kitchen display.|95% of orders visible within 3<br>seconds under normal connectivity.|
|Order status freshness|Time from staff status update to<br>customer/waiter/owner screens.|95% of updates visible within 3<br>seconds.|
|Order-to-table accuracy|Orders delivered to the intended<br>table.|At least 99% during a monitored<br>pilot.|



|**Measure**|**How it is measured**|**Initial proposed target**|
|---|---|---|
|Payment reconciliation|Successful online payments<br>matched to the correct bill.|100% of gateway-confirmed<br>payments reconciled; exceptions<br>flagged.|
|Digital order adoption|Eligible dine-in orders placed<br>through QR.|Target set after a 2–4 week baseline.|
|Order preparation time|Time between accepted and ready<br>status.|Measured by item/category and<br>compared over time.|
|Owner report consistency|Dashboard totals compared with<br>order/payment ledger.|Totals reconcile with source records.|



## **2. Overall description** 

### **2.1 Product perspective** 

A modular web application serves customers, kitchen staff, waiters and owners from one Java backend and relational database. Customers scan a table-specific QR and use a mobile browser without installing an app. Staff authenticate and access role-specific screens. 

### **2.2 Users and permissions** 

|**Role**|**Main purpose**|**Typical permissions**|
|---|---|---|
|Customer|Use the QR menu at a particular<br>table.|View menu; add items; submit<br>order; see own table session/order<br>status; call waiter; view bill; start<br>payment; view payment result.|
|Waiter|Manage floor service and customer<br>requests.|View assigned/all permitted tables;<br>see order details; acknowledge<br>waiter calls; accept table service<br>tasks; mark items delivered/served;<br>request bill help.|
|Kitchen staff|Prepare orders.|View kitchen queue; accept/start<br>preparation; update item/order<br>status; mark items ready; flag<br>unavailable items or preparation<br>issues.|
|Owner|Control the restaurant and see<br>business performance.|Manage settings, menu, tables, staff<br>access, taxes/charges, reports,<br>payments, and operational<br>overrides.|
|Manager|Run daily operations on behalf of<br>owner.|Manage orders, tables, staff<br>assignments, item availability, shift<br>operations, and approved reports;<br>restricted from sensitive owner<br>settings where configured.|
|Cashier (optional role)|Handle counter and payment tasks.|View bills, record permitted<br>payment methods, confirm<br>cash/card terminal payments,<br>process approved refunds, close<br>bills.|



|**Role**|**Main purpose**|**Typical permissions**|
|---|---|---|
|Platform administrator (only for<br>hosted SaaS)|Support the software platform, not<br>restaurant operations.|Manage tenant<br>deployment/support metadata; no<br>routine access to restaurant<br>transaction content unless explicitly<br>authorised.|



### **2.3 Operating environment** 

Customer smartphones, waiter phones/tablets, kitchen displays and owner computers connect to the application over HTTPS. A Java 21 runtime, Spring Boot 3.x, MySQL 8 and a supported browser are the proposed baseline. Actual hardware sizing, network coverage and printer requirements must be confirmed. 

### **2.4 Main workflow** 

Scan QR → validate table/session → browse menu → confirm cart → create order → kitchen accepts and prepares → waiter collects and serves → calculate bill → verify payment → close session → update reports. Customers may request assistance or place additional orders within the active session. 

## **3. External interface requirements** 

|**Surface**|**Typical device**|**Primary users**|
|---|---|---|
|Customer QR web app / PWA|Customer mobile phone browser|Dine-in customers|
|Waiter dashboard|Phone or tablet|Waiters and floor staff|
|Kitchen Display System|Kitchen tablet, touch display, or<br>monitor|Kitchen staff|
|Owner/manager dashboard|Desktop, laptop, or tablet|Owner and managers|
|Admin/settings area|Desktop or tablet|Owner/authorised managers|



### **3.1 User interface** 

Use Thymeleaf, Bootstrap 5, HTML, CSS and JavaScript. Provide a light background, clear navigation, large touch targets, readable labels, consistent status text and minimal animation. Customer pages are mobilefirst; kitchen screens prioritise table numbers and action buttons; waiter screens group tasks by table; owner screens use summary cards and searchable tables. Provide loading, empty, error and success states. 

### **3.2 Software and communication interfaces** 

Spring MVC/REST endpoints handle requests; Spring Data JPA connects to MySQL; WebSocket/STOMP provides authorised live updates with polling/reconnect fallback. ZXing generates table QR codes. A payment adapter communicates with a supported provider over HTTPS and verifies callbacks. Razorpay is a candidate, not a confirmed provider. Browser printing and CSV exports are planned; physical printer integration depends on discovery. 

## **4. Functional requirements** 

The original FR-001–FR-040 identifiers and priorities are retained. P0 = core release; P1 = important expansion; P2 = later enhancement. Phase numbers below refer to the consolidated three-phase plan. 

|**ID**|**Requirement**|**Priority**|**Phase**|
|---|---|---|---|
|FR-001|The system shall allow an<br>owner/manager to create<br>and configure a restaurant<br>profile.|P0|1|
|FR-002|The system shall allow<br>authorised staff to create<br>tables and assign each<br>table a unique QR identity.|P0|1|
|FR-003|The customer QR page<br>shall identify the<br>restaurant and table<br>without asking the<br>customer to install an<br>application.|P0|1|
|FR-004|The system shall display<br>the current published<br>menu, categories, item<br>descriptions, prices,<br>options, and availability.|P0|1|
|FR-005|The customer shall be able<br>to add, update, and<br>remove items in a cart<br>before submitting an<br>order.|P0|1|
|FR-006|The system shall validate<br>item availability and prices<br>again when an order is<br>submitted.|P0|1|
|FR-007|The system shall create a<br>unique order number and<br>preserve an order-time<br>snapshot of item names,<br>prices, modifiers, and<br>applicable charges.|P0|1|
|FR-008|The system shall associate<br>every dine-in order with a<br>valid restaurant, table,<br>and table session.|P0|1|
|FR-009|New orders shall appear in<br>the authorised owner,<br>kitchen, and waiter<br>interfaces in near real<br>time.|P0|2|
|FR-010|Kitchen staff shall be able<br>to accept, start,<br>pause/hold where<br>permitted, and mark<br>orders or items ready.|P0|2|
|FR-011|The waiter interface shall<br>group active orders and<br>service tasks by table.|P0|2|
|FR-012|Waiters shall be able to<br>mark ready items as out<br>for delivery and<br>served/delivered.|P0|2|



|**ID**|**Requirement**|**Priority**|**Phase**|
|---|---|---|---|
|FR-013|Customers shall be able to<br>see order confirmation<br>and current order status<br>for their table session.|P0|1–2|
|FR-014|Customers shall be able to<br>submit a waiter-call<br>request linked to their<br>table.|P0|2|
|FR-015|Waiters/managers shall be<br>able to acknowledge and<br>resolve waiter-call<br>requests.|P0|2|
|FR-016|The system shall notify<br>relevant staff when a new<br>order, ready item, or<br>waiter request arrives.|P0|2|
|FR-017|The system shall calculate<br>a bill from the relevant<br>table/session orders and<br>configured charges.|P0|2|
|FR-018|The system shall initiate<br>supported QR payments<br>through a configured<br>payment provider.|P0|2|
|FR-019|The system shall verify<br>online payment status<br>through trusted server-<br>side provider evidence.|P0|2|
|FR-020|The system shall reconcile<br>a payment to the correct<br>bill and prevent duplicate<br>payment processing.|P0|2|
|FR-021|Authorised staff shall be<br>able to record cash or<br>other offline payment<br>methods with an audit<br>record.|P0|2|
|FR-022|The owner dashboard<br>shall show current orders,<br>open tables, sales<br>summary, payment state,<br>and operational alerts.|P0|2|
|FR-023|The owner shall be able to<br>manage menu categories,<br>items, images, prices,<br>modifiers, and availability.|P0|1|
|FR-024|The owner/manager shall<br>be able to manage staff<br>accounts, roles, and<br>access permissions.|P0|1|
|FR-025|The system shall provide<br>reports for sales, order<br>count, top-selling items,<br>category performance,<br>and peak periods.|P0|2|



|**ID**|**Requirement**|**Priority**|**Phase**|
|---|---|---|---|
|FR-026|The system shall retain an<br>audit history for important<br>changes to orders,<br>payments, menu, users,<br>and settings.|P0|1–2|
|FR-027|The system shall support<br>order and item<br>cancellation with a reason<br>and appropriate<br>payment/refund handling.|P0|2|
|FR-028|The system shall provide<br>an authorised manual<br>recovery path when a<br>network or payment-<br>provider issue occurs.|P0|2|
|FR-029|The system should<br>support item-level kitchen<br>preparation and partial<br>readiness.|P1|2|
|FR-030|The system should<br>support floor sections,<br>kitchen stations, and<br>waiter assignments.|P1|2|
|FR-031|The system should<br>support configurable<br>discounts, coupons,<br>service charges, and tips if<br>approved by the owner.|P1|2|
|FR-032|The system should<br>support inventory items,<br>units, stock movements,<br>and low-stock alerts.|P1|3|
|FR-033|The system should<br>support recipe/BOM<br>mapping from menu items<br>to ingredients.|P1|3|
|FR-034|The system should<br>support vendor records<br>and purchase orders.|P1|3|
|FR-035|The system should report<br>estimated ingredient<br>usage, wastage, and food<br>cost where reliable recipe<br>data exists.|P1|3|
|FR-036|The system could support<br>shifts, staff attendance,<br>and shift handover<br>records.|P2|3|
|FR-037|The system could support<br>multiple branches under<br>one owner account.|P2|3 (optional)|
|FR-038|The system could support<br>loyalty, promotions, and<br>opted-in customer<br>profiles.|P2|3 (optional)|



|**ID**|**Requirement**|**Priority**|**Phase**|
|---|---|---|---|
|FR-039|The system could export<br>reports for accounting and<br>tax workflows.|P2|3|
|FR-040|The system could support<br>takeaway/delivery order<br>channels after dine-in<br>workflows are stable.|P2|3 (optional)|



### **4.1 Additional planned ERP requirements** 

The three-phase plan additionally specifies expense recording and approval, cash drawer opening/closing and reconciliation, stock reservations at acceptance and consumption at preparation, and recipe versioning. These are proposed implementation refinements rather than new original FR identifiers. 

## **5. Non-functional requirements** 

|**Area**|**Requirement**|
|---|---|
|Performance|Menu and table pages should load quickly on ordinary<br>mobile networks. Proposed initial target: common<br>menu views under 3 seconds on a representative<br>connection; validate in pilot.|
|Real-time updates|Order/status/service events should appear on<br>connected authorised screens within a few seconds<br>under normal connectivity.|
|Availability|The system should define business-hour availability and<br>a recovery procedure for internet, database, or provider<br>outages.|
|Reliability|Order creation and payment reconciliation must be<br>transaction-safe and idempotent; duplicate submissions<br>must not create duplicate orders/charges.|
|Security|Use HTTPS, secure password/session handling, role-<br>based access, input validation, rate limiting, secret<br>management, and secure QR tokens.|
|Privacy|Collect only information needed for<br>order/service/payment workflows. Avoid collecting<br>customer identity unless required by the restaurant’s<br>process.|
|Auditability|Record sensitive actions such as payment changes,<br>refunds, discounts, cancellations, role changes, and<br>manual overrides.|
|Usability|Customer checkout should be simple on mobile.<br>Kitchen/waiter interfaces should minimise taps and<br>make table/order identity obvious.|
|Accessibility|Use readable contrast, clear status text/icons, keyboard<br>support where relevant, and large touch targets.|
|Maintainability|Use documented modules, tests, environment<br>separation, database backups, and clear deployment<br>instructions.|
|Scalability|Support the expected number of tables, orders, and<br>connected staff devices for the target restaurant; size<br>infrastructure after discovery.|



|**Area**|**Requirement**|
|---|---|
|Observability|Log operational errors and payment callbacks safely|
||without storing secrets or unnecessary|
||personal/payment data.|



The proposed pilot target is 95% of order and status events visible within three seconds under normal connectivity. Menu views should load within three seconds on a representative connection. Capacity and availability targets require owner confirmation and measured tests. 

## **6. Business rules and data requirements** 

### **6.1 Operational policies** 

|**Area**|**Proposed rule**|
|---|---|
|QR/table identity|Each QR identifies one restaurant and table. Tokens<br>should be non-guessable and revocable. A QR is not<br>proof of customer identity.|
|Table session|A table can have an active dining session. The<br>restaurant must define how sessions open, close, and<br>handle a new party while an old bill remains unpaid.|
|Order acceptance|An order is not assumed accepted merely because it<br>was submitted. It remains placed/pending until kitchen<br>or authorised staff accepts it.|
|Price snapshots|Prices and tax/charge values are snapshotted at order<br>submission so later menu edits do not rewrite past<br>orders.|
|Item availability|An unavailable item cannot be newly ordered. If<br>availability changes after submission, staff must use a<br>controlled substitution/cancellation process.|
|Customer changes|The restaurant must define whether a customer can<br>edit/cancel before acceptance and when staff approval<br>is required.|
|Kitchen authority|Kitchen staff update preparation states; they do not<br>change bill totals or payment status.|
|Waiter authority|Waiters update delivery/service states and service<br>requests; they do not edit historical item prices.|
|Owner overrides|Overrides such as discounts, cancellations, refunds, and<br>manual payment confirmation require permission,<br>reason, timestamp, and audit log.|
|Payment truth|A payment is successful only when verified by the<br>payment provider or an authorised manual payment<br>workflow.|
|Refunds|Refunds are separate financial events linked to the<br>original payment and bill. They do not delete the<br>original payment.|
|Tips/split bills|These are optional and need explicit owner<br>confirmation before inclusion in the first release.|
|Order closure|The restaurant must define whether an order closes<br>when all items are served, when the bill is paid, or only<br>after both conditions are satisfied.|



### **6.2 Order lifecycle** 

|**Status**|**Meaning**|**Who normally changes it**|
|---|---|---|
|PLACED|Customer submitted the order; it is<br>recorded and awaiting restaurant<br>acceptance.|System/customer submission|
|ACCEPTED|Restaurant accepted the order for<br>preparation.|Kitchen or authorised manager|
|PREPARING|Kitchen has started preparation.|Kitchen|
|READY|All relevant items are ready for<br>collection/service, or an individual<br>item is ready.|Kitchen|
|OUT_FOR_DELIVERY|Waiter has collected the ready<br>item/order and is taking it to the<br>table.|Waiter|
|SERVED|Food has been delivered to the<br>table.|Waiter|
|COMPLETED|Order service is finished and the<br>order is closed according to<br>restaurant rules.|System/authorised staff|
|REJECTED|Restaurant cannot accept the order;<br>reason must be captured.|Kitchen/manager|
|CANCELLED|Order or item was cancelled under<br>the permitted cancellation policy.|Authorised customer/staff/system<br>rule|
|ON_HOLD|Order is paused due to a service,<br>stock, or operational issue.|Authorised staff|



### **6.3 Conceptual data model** 

|**Entity**|**Purpose / key relationships**|
|---|---|
|Restaurant|Restaurant profile, timezone, currency, tax/charge<br>settings, operating status.|
|User / StaffProfile|Login identity, role, permissions, staff profile, assigned<br>sections.|
|DiningArea / Table|Restaurant floor section, table number/name, QR token<br>reference, table status.|
|TableSession|A party’s active table session, opened/closed<br>timestamps, session status.|
|MenuCategory / MenuItem|Published menu structure, descriptions, prices, item<br>status, images.|
|ModifierGroup / ModifierOption|Item variants, add-ons, required/optional selections,<br>price adjustments.|
|Order / OrderItem|Order header, table/session, order number, status, item<br>snapshots, quantities, notes.|
|OrderStatusEvent|Append-only timeline of status changes, actor,<br>timestamp, and reason.|
|ServiceRequest|Waiter call, request category, table/session, status,<br>acknowledgement, resolution.|
|Bill / BillLine|Bill total, item references/snapshots, discounts, taxes,<br>charges, rounding, due amount.|
|Payment / PaymentEvent|Payment attempt, provider reference, amount, status,<br>webhook verification, refund linkage.|



|**Entity**|**Purpose / key relationships**|
|---|---|
|InventoryItem / StockMovement|Ingredient master, unit,<br>received/consumed/wasted/adjusted stock<br>movements.|
|Recipe / RecipeIngredient|Menu-item recipe and ingredient quantities for<br>costing/stock deduction.|
|Vendor / PurchaseOrder / GoodsReceipt|Supplier, ordered quantity/cost, received items,<br>purchase history.|
|AuditLog|Who performed a sensitive action, what changed,<br>when, and why.|
|Notification|In-app/push/sound notification event and<br>delivery/acknowledgement status.|



MySQL shall enforce primary and foreign keys, unique order/payment references and appropriate indexes. Use DECIMAL and Java BigDecimal for money; preserve order-time price snapshots, status history and audit events. Use transactions and idempotency keys for order creation and payment callbacks. Customer session credentials must be separate from permanent table QR tokens. 

### **6.4 Reporting requirements** 

|**Report**|**Key information**|**Owner question answered**|
|---|---|---|
|Sales summary|Gross sales, discounts,<br>taxes/charges, refunds, net<br>collected, and outstanding bills.|How much did the restaurant sell<br>and collect?|
|Top-selling items|Quantity sold and revenue by menu<br>item for a selected period.|Which items are ordered most<br>often?|
|Category performance|Orders, quantities, and revenue by<br>category.|Which menu categories perform<br>best?|
|Peak hours|Order count and sales grouped by<br>hour/day.|When is the restaurant busiest?|
|Average order value|Net sales divided by valid<br>completed/paid orders using a<br>stated definition.|What is the average spend per<br>order?|
|Order timing|Time from placed to accepted,<br>accepted to ready, ready to served.|Where are service delays<br>happening?|
|Cancellations|Cancelled items/orders, reasons,<br>time, and actor.|What is causing order loss?|
|Payment reconciliation|Provider transactions, payment<br>method,<br>successful/failed/pending/refunded<br>states.|Do payments match bills?|
|Staff/service view|Assigned orders, waiter requests,<br>and service timings, with context.|Where can service operations<br>improve?|
|Inventory and wastage|Stock on hand, consumption<br>estimates, stock adjustments, and<br>waste.|Which ingredients need attention?|



Reports must identify the period, timezone, filters and calculation definitions. Distinguish order value, collected payments, refunds and estimated costs; do not present estimated contribution as audited profit. 

## **7. System architecture and design** 

The selected implementation is a modular monolith. The original proposal suggested Node/TypeScript and PostgreSQL as alternatives; this SRS follows the requested Java/MySQL stack instead. 

|**Layer**|**Selected technology**|
|---|---|
|Presentation|Thymeleaf, Bootstrap 5, HTML/CSS/JavaScript, Chart.js|
|Application|Java 21, Spring Boot 3.x, Spring MVC, Spring Security|
|Persistence|MySQL 8, Spring Data JPA/Hibernate, Flyway|
|Real-time|WebSocket/STOMP, reconnect and polling fallback|
|Integration|ZXing, payment provider adapter|
|Build and testing|Maven, JUnit, Mockito, Postman|



Use controller, service, repository, entity, DTO, security, configuration and exception packages with clear business-module boundaries. Deploy initially as one restaurant instance with isolated configuration/database. Use environment variables for secrets, HTTPS, secure sessions, backups and documented restoration. 

### **7.1 Security and failure handling** 

Enforce permissions server-side and scope records and subscriptions to the correct restaurant and session. Hash passwords, validate inputs, rate-limit public actions, protect uploads and never store UPI PINs or card CVVs. Verify payment signatures, amounts and references before marking a bill paid. 

|**Scenario**|**Expected behaviour**|
|---|---|
|Customer network drops after tapping submit|Show submission state and allow safe status re-check.<br>Use an idempotency key so retry does not create a<br>duplicate order.<br>i|
|Kitchen screen disconnects|Reconnect and reload the active queue from the server;<br>do not rely only on missed socket messages.<br>i i|
|Payment is pending|Keep bill unpaid/pending until verified. Provide a status<br>refresh and staff reconciliation view.|
|Payment webhook arrives twice|Process idempotently; do not double-count or duplicate<br>receipts.|
|Payment succeeds but browser closes|Server-side payment event updates the bill; reopening<br>the table page shows the verified result.|
|Item becomes unavailable after order placement|Notify staff, then use an authorised item<br>cancellation/substitution and refund/adjustment flow.|
|Kitchen rejects an order|Record reason, notify waiter/owner/customer as<br>configured, and trigger payment adjustment/refund<br>handling if necessary.|
|QR is damaged or table changes|Owner/manager can regenerate or revoke the QR; old<br>tokens should stop working according to policy.|
|Owner changes menu price|New orders use the new price; existing order/bill<br>snapshots retain the original agreed price.|



## **8. UML and DFD diagrams** 

The following 12 figures are reproduced from the supplied UML_DFD_Diagrams.pdf (pages 2–13). They describe the core dine-in workflow, not the full Phase 3 ERP expansion. The class diagram is conceptual; the relational schema may use role associations rather than literal Java inheritance. The state diagram omits ON_HOLD and item-level transitions, which remain specified in the textual requirements. 

### **8.1 DFD Level 0 (Context Diagram)** 

Figure 1: DFD Level 0 (Context Diagram) 



<!-- Start of picture text -->
Kitchen Staff<br>new order tickets<br>Customer<br>menu, order status, bill, receipt accept, preparing, ready<br>QR scan, order, service call, payment<br>0 ready orders, service calls<br>QR Restaurant Waiter<br>Ordering and<br>Management System delivered, served<br>sales and order reports.<br>Owner / Manager menu, prices, staff, tables payment request<br>payment confirmation<br>Payment Gateway<br>Level 0 DFD (context diagram): one process, five external entities<br><!-- End of picture text -->

Figure 1. DFD Level 0 (Context Diagram) (supplied diagram PDF, page 2). 

Shows the system as one process exchanging menu, order, service, reporting and payment data with Customer, Kitchen Staff, Waiter, Owner/Manager and Payment Gateway. 

### **8.2 DFD Level 1** 

#### Figure 2: DFD Level 1 



<!-- Start of picture text -->
D1 Tables D2 Menu Customer * Owner / Manager Kitchen Staff<br>table, session menu and price updates accept, preparing, ready<br>Customer * table / QRValidate1.0 valid session Manage menuand orders2.0 preparationKitchen3.0<br>save ordeg new orders<br>status update<br>D3Orders<br>ready orders order totals orderdata<br>Waiter pickup and call alertsdelivered. served serviceWaiter4.0 call waiter Customer * Billing andpaymment5.0 paid bill D4Bills and Payments payment dats Generatereports6.0<br>service request<br>D5 Service Requests Payment Gateway Owner / Manager *<br>Level 1 DFD. * = same extemal entity drawn again only to avoid crossing lines. D1-D5 = data stores<br><!-- End of picture text -->

##### Figure 2. DFD Level 1 (supplied diagram PDF, page 3). 

Decomposes the system into QR validation, menu/order management, kitchen preparation, waiter service, billing/payment and reporting. Data stores represent tables, menu, orders, bills/payments and service requests. 

### **8.3 Use Case Diagram** 

Figure 3: Use Case Diagram 



<!-- Start of picture text -->
QR-Based Restaurant Ordering and Management System<br>«include» Validate table<br>Scan table QR<br>«include»<br>View menu Accept and prepare order<br>o天K<br>Place order Mark order ready<br>Deliver and serve order<br>Track order status Kitchen StaffK<br>Customer Handle service call Waiter<br>Call waiter K<br>Pay bill Verify payment<br>Payment Gateway<br>Manage menu and tables<br>View sales reports<br>Y<br>Dashed arrow = «include» (the first use case always uses the second)<br>Owner / Manager<br><!-- End of picture text -->

Figure 3. Use Case Diagram (supplied diagram PDF, page 4). 

Identifies customer ordering, tracking, waiter calls and payment; kitchen preparation; waiter delivery; owner management and reports. QR validation and payment verification are included use cases. 

8.4 Class Diagram 



<!-- Start of picture text -->
Figure 4: Class Diagram<br><!-- End of picture text -->



<!-- Start of picture text -->
User (abstract)<br>- userld<br>- name<br>- role<br>+ login()<br>Waiter KitchenStaff Owner<br>+ viewReadyOrders() + acceptOrder() + manageMenu()<br>+ markServed() + markReady() + viewReports()<br>serves<br>DiningTable TableSession order Orderltem Menultem<br>- tableNo- statusgrken has - sessionld- openedAt places - total- orderldstatus contains - price- quantity refers to - nameisAvailableprice<br>+ close() + updateStatus()<br>1<br>raises billed as<br>ServiceRequest Bill Payment<br>- status- type - billld- status- amount paid by - status- paymentld- method<br>+ resolve() + calculate() + verify()<br>Hollow triangle = inheritance (IS-A). Filled diamond = composition (Order owns its OrderItems). Open arrow = association with multiplicity.<br><!-- End of picture text -->

Figure 4. Class Diagram (supplied diagram PDF, page 5). 

Models User, Waiter, KitchenStaff, Owner, DiningTable, TableSession, Order, OrderItem, MenuItem, ServiceRequest, Bill and Payment and their conceptual relationships. 

### **8.5 Sequence Diagram – Customer Places an Order** 

Figure 5: Sequence Diagram - Customer Places an Order 



<!-- Start of picture text -->
Customer App Server Database Staff Screens<br>Customer<br>Scan table QR<br>validateTable(token)<br>find table and session<br>alt [invalid or expired QR]<br>error<br>Ask to scan again<br>[valid]<br>menu<br>select items, confirm cart<br>placeOrder(items)<br>check price and availability<br>save order (status Placed)<br>notify kitchen, waiter, owner<br>order confirmation<br>Order placed<br>Customer App Server Database Staff Screens<br>Customer<br><!-- End of picture text -->

Figure 5. Sequence Diagram – Customer Places an Order (supplied diagram PDF, page 6). 

Shows QR validation, invalid-token handling, menu display, server-side price and availability checks, order persistence and staff notification. 

### **8.6 Sequence Diagram – Kitchen and Waiter Workflow** 

Figure 6: Sequence Diagram - Kitchen and Waiter Workflow 



<!-- Start of picture text -->
Kitchen Server Waiter Customer<br>new order ticket<br>accept order<br>status Accepted<br>start preparing<br>status Preparing<br>mark ready<br>order ready for pickup<br>out for delivery<br>status Out for delivery<br>mark served<br>status Served<br>Kitchen Server Waiter Customer<br><!-- End of picture text -->

Figure 6. Sequence Diagram – Kitchen and Waiter Workflow (supplied diagram PDF, page 7). 

Shows the kitchen accepting, preparing and marking food ready, then the waiter collecting and serving it while the server updates the customer. 

### **8.7 Sequence Diagram – QR Payment** 

Figure 7: Sequence Diagram - QR Payment 



<!-- Start of picture text -->
Server Payment Gateway<br>Customer<br>request bill<br>calculate bill<br>create payment QR or link<br>payment page<br>pay<br>confirmation (callback)<br>alt [payment verified]<br>mark bill PAID<br>receipt<br>[pending or failed]<br>payment failed, try again<br>Server Payment Gateway<br>Customer<br><!-- End of picture text -->

Figure 7. Sequence Diagram – QR Payment (supplied diagram PDF, page 8). 

Shows bill calculation, provider payment request, callback and verification. A receipt follows verified payment; pending or failed attempts remain unresolved. 

### **8.8 Activity Diagram – Complete Ordering Workflow** 

Figure 8: Activity Diagram - Complete Ordering Workflow 



<!-- Start of picture text -->
Customer System Kitchen Waiter<br>Scan table QR<br>QR valid?<br>Reject order and<br>Yes notify customer<br>Browse menu and<br>add items to cart No<br>Place order saves order, notifies staffServer validates prices, accepts?Kitchen<br>Yes<br>Prepare food<br>Mark order ready Deliver foodto table<br>Request bill Mark order served<br>Yes<br>Pay by QR / link verified?Payment Generate receipt<br><!-- End of picture text -->

Figure 8. Activity Diagram – Complete Ordering Workflow (supplied diagram PDF, page 9). 

Swimlanes describe customer, system, kitchen and waiter responsibilities, including invalid QR, rejection and payment retry branches. 

### **8.9 State Machine Diagram – Order Lifecycle** 

Figure 9: State Machine Diagram - Order Lifecycle 



<!-- Start of picture text -->
Placed<br>kitchen accepts<br>Accepted<br>cooking starts<br>Preparing<br>food ready<br>Ready kitchen rejects customer cancels<br>waiter picks up<br>OutForDelivery<br>delivered to table<br>Served<br>closed<br>Completed Rejected Cancelled<br><!-- End of picture text -->

Figure 9. State Machine Diagram – Order Lifecycle (supplied diagram PDF, page 10). 

Shows Placed, Accepted, Preparing, Ready, OutForDelivery, Served and Completed, with rejection and cancellation paths. Textual rules additionally cover ON_HOLD and partial item readiness. 

### **8.10 Component Diagram** 

##### Figure 10: Component Diagram 



<!-- Start of picture text -->
Presentation layer Application server Backend modules Data and external<br>pay API<br>Billing Payment Gateway<br>Customer UI<br>Order<br>Waiter UI Application Notification<br>server<br>REST API and<br>real-time updates<br>Kitchen UI (WebSocket) Menu Database<br>Owner UI Table and QR<br>Reporting<br><!-- End of picture text -->

Figure 10. Component Diagram (supplied diagram PDF, page 11). 

Separates presentation interfaces, application server, billing, ordering, notification, menu, table/QR and reporting modules, database and payment gateway. 

### **8.11 Deployment Diagram** 

##### Figure 11: Deployment Diagram 



<!-- Start of picture text -->
«device» Client devices<br>«server» Database<br>Customer mobile browser HTTPS «server» Application server<br>Database<br>SQL<br>Web application<br>Waiter phone / tablet and API<br>(runs on the server)<br>Kitchen display screen<br>HTSAPI «external» Provider<br>Payment provider<br>Owner computer / tablet<br><!-- End of picture text -->

Figure 11. Deployment Diagram (supplied diagram PDF, page 12). 

Shows client browsers/devices communicating with an application server, database and external payment provider. Java and MySQL are the selected implementations. 

### **8.12 Package Diagram** 

Figure 12: Package Diagram 



<!-- Start of picture text -->
Reporting<br>Kitchen Waiter Services Billing<br>Ordering<br>Menu Management Table and QR Management User Management<br><!-- End of picture text -->

Figure 12. Package Diagram (supplied diagram PDF, page 13). 

Shows dependencies among ordering, kitchen, waiter services, billing, reporting, menu, table/QR and user management packages. Phase 3 modules are not depicted. 

## **9. Three-phase implementation roadmap** 

|**Phase**|**Scope**|**Exit condition**|
|---|---|---|
|1 – Foundation and QR ordering|Authentication, restaurant setup,<br>menu, tables, QR, sessions, cart,<br>order placement and basic owner<br>view.|Customer can scan QR and submit a<br>valid order saved in MySQL.|
|2 – Live operations and payments|Kitchen, waiter, live status, service<br>requests, billing, payment<br>verification, refunds and core<br>reports.|End-to-end dine-in workflow passes<br>acceptance tests.|
|3 – ERP and hardening|Inventory, recipes, suppliers,<br>purchases, wastage, expenses, cash,<br>shifts, advanced reports,<br>deployment and pilot.|Stock and financial records<br>reconcile; regression and recovery<br>tests pass.|



All phases are cumulative. Optional growth modules remain disabled until approved. Discovery and pilot validation occur before deployment. 

## **10. Acceptance criteria and verification** 

The following tests are planned; no implementation or execution evidence was supplied. 

|**Test area**|**Requirement IDs**|**Expected result**|
|---|---|---|
|Setup and QR|FR-001–004, 023–024|Create menu/table/staff; scan<br>correct QR; reject revoked token.|
|Cart and order|FR-005–008, 013|Validate prices and availability; save<br>unique order and snapshots; retry<br>without duplication.|
|Kitchen and waiter|FR-009–012, 016, 029–030|Order appears on authorised<br>screens; partial readiness and<br>delivery update customer.|
|Service requests|FR-014–015|Call waiter, acknowledge, resolve;<br>duplicate taps grouped.|
|Billing and payment|FR-017–021, 027–028, 031|Calculate bill; verify callback; reject<br>mismatch; duplicate callback safe;<br>manual payment audited.|
|Reports and audit|FR-022, 025–026, 039|Compare totals to ledger; verify<br>actor and timestamp; test exports.|
|Inventory and purchasing|FR-032–035|Receive stock, reserve/consume<br>once, release cancelled<br>reservations; report wastage.|
|Staff and optional modules|FR-036–038, 040|Test shifts; optional features remain<br>disabled unless approved.|
|Security and recovery|All relevant FRs|Reject unauthorised roles and cross-<br>session access; reconnect; restore<br>backup.|



Use JUnit/Mockito, integration tests against MySQL, browser-based role tests and payment sandbox tests. A pilot must measure latency, table accuracy and payment reconciliation. 

## **11. Risks, assumptions and limitations** 

|**Risk**|**Potential impact**|**Mitigation**|
|---|---|---|
|Unreliable restaurant Wi-Fi|Orders or status updates appear<br>delayed.|Test actual coverage; reconnect<br>from server state; provide staff<br>fallback workflow.|
|Kitchen staff do not use the display<br>consistently|Statuses become inaccurate and<br>waiter coordination breaks.|Use simple large controls, training,<br>visible queue ownership, and<br>operational SOPs.|
|Payment callback delays or failures|Customer payment and bill state<br>disagree.|Use provider verification, pending<br>state, idempotent webhooks, and<br>reconciliation tools.|
|Wrong table QR or QR sharing|Order goes to an unintended table.|Unique table token, visible table<br>confirmation, token revocation,<br>staff-assisted correction.|
|Menu or stock is not kept current|Customers order unavailable items.|Easy availability controls and clear<br>responsibility for menu updates.|
|Incorrect tax/charge configuration|Bills are wrong.|Confirm tax rules with<br>owner/accountant; store effective<br>configuration and test sample bills.|
|Scope becomes too broad|Core ordering takes too long to<br>launch.|Prioritise the dine-in order lifecycle;<br>phase inventory, HR, loyalty, and<br>multi-branch features.|
|Reports use unclear definitions|Owner makes decisions from<br>misleading numbers.|Document formulas, time range,<br>payment/cancellation handling, and<br>reconcile against source<br>transactions.|
|Staff access is over-permissive|Financial or operational actions are<br>misused.|Least privilege, role tests, audit logs,<br>and owner-controlled permissions.|



### **11.1 Decisions requiring confirmation** 

|**Topic**|**Question to confirm**|
|---|---|
|Restaurant format|Is this one restaurant, a cafe, a quick-service restaurant,<br>or a full-service dine-in restaurant? Does it have one<br>kitchen or multiple stations?|
|Tables and sections|How many tables are there? Are there indoor/outdoor<br>sections, private rooms, or table combinations?|
|Ordering policy|Can customers order multiple times from one table?<br>Can they add items after the first order? Can they<br>edit/cancel an order after submission?|
|Kitchen workflow|Does the kitchen accept each order manually? Does it<br>need item-level statuses or multiple kitchen stations?|
|Waiter workflow|Are tables assigned to waiters? Can any waiter serve<br>any table? Who resolves waiter calls?|
|Customer identity|Should customers order as guests, enter a phone<br>number, or use OTP? Is any customer profile or loyalty<br>feature needed?|
|Billing|Are taxes, service charges, discounts, tips, split bills, or<br>partial payments required? What rules does the<br>restaurant follow?|
|Payment provider|Which payment provider or QR method does the<br>restaurant already use? Is automated payment<br>confirmation required?|



|**Topic**|**Question to confirm**|
|---|---|
|Receipts and printers|Is a kitchen printer, bill printer, or customer receipt<br>required, or are screens sufficient?|
|Inventory|Should the first release deduct ingredients<br>automatically from recipes, or should stock<br>management be a later phase?|
|Owner reports|Which reports are essential daily: sales, item ranking,<br>category sales, peak time, staff performance, stock, or<br>profit?|
|Hardware and internet|What devices will kitchen and waiters use? Is Wi-Fi<br>reliable across the restaurant? Is a backup connection<br>needed?|
|Deployment model|Should each restaurant have a separate deployment<br>and database, or is a shared multi-restaurant SaaS<br>expected?|
|Operations|Who updates prices/availability, closes tables, handles<br>refunds, reconciles payments, and reviews daily<br>reports?|



The supplied diagrams cover the core workflow only; additional inventory, purchasing, expenses and staff design diagrams are not supplied. The exact tax policy, payment provider credentials, printer needs, capacity and deployment environment remain unconfirmed. 

## **12. Glossary** 

|**Term**|**Meaning**|
|---|---|
|QR table code|A QR code that opens the customer ordering page for a<br>specific restaurant table.|
|Table session|The active dining period for a party at a table, used to<br>associate orders and bills.|
|Order|A customer request containing one or more menu<br>items.|
|Order item|A line within an order, including quantity, modifiers,<br>notes, and price snapshot.|
|KDS|Kitchen Display System: the screen used by kitchen staff<br>to receive and update preparation work.|
|Waiter call / service request|A request from a customer table for staff assistance.|
|Bill|The amount payable for one or more orders associated<br>with a table/session.|
|Dynamic payment QR|A QR/payment request generated for a specific amount<br>or bill through a supported provider.|
|Webhook|A server-to-server event sent by a payment provider to<br>report a payment status change.|
|Idempotency|A control that makes repeated requests produce one<br>logical order/payment result rather than duplicates.|
|Recipe / BOM|The ingredient quantities associated with preparing one<br>menu item.|
|Stock movement|A recorded increase, decrease, or adjustment of<br>ingredient inventory.|



