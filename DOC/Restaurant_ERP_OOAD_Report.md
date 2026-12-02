OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

### **OOAD CASE STUDY REPORT** 

# QR-Based Restaurant Ordering and Management System 

Unified Modeling Language (UML) diagrams and explanations 

Submitted by: ______________________________ Enrollment / Roll No.: ________________________ Semester / Division: _________________________ Submitted to: ______________________________ Department / University: _____________________ Academic Year: ____________________________ 

Restaurant Ordering and Management System  |  1 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **1. Introduction and case study** 

#### **Problem statement** 

Traditional restaurants often take orders manually and pass them from the waiter to the kitchen. During busy hours, this can cause delays, incorrect orders and difficulty tracking food preparation. Customers may have to wait to call a waiter or request a bill. Owners may also find it difficult to monitor sales and popular food items. 

#### **Proposed solution** 

The proposed system allows a customer to scan the QR code on a restaurant table, browse the menu, place an order, track its progress, call a waiter and pay digitally. Orders appear on the kitchen, waiter and owner dashboards. Kitchen staff accept and prepare orders, waiters deliver them, and the owner manages restaurant operations and views sales reports. 

#### **Objectives** 

- Reduce manual order entry and communication errors. 

- Connect customers, kitchen staff, waiters and owners through one system. 

- Track orders and service requests in real time. 

- Support verified digital payments and useful sales reports. 

#### **Main actors** 

Customer, Kitchen Staff, Waiter, Owner/Manager and external Payment Gateway. Each actor has a different responsibility and level of access. 

#### **Scope** 

This report focuses on the core dine-in ordering, service, billing and management workflow. Additional ERP modules such as inventory and purchasing may be added later. 

Restaurant Ordering and Management System  |  2 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **2. UML diagram index** 

01. Use Case Diagram 

02. Class Diagram 

03. Sequence Diagram – Customer Places an Order 

04. Sequence Diagram – Kitchen and Waiter Workflow 

05. Sequence Diagram – QR Payment 

06. Activity Diagram – Complete Ordering Workflow 

07. State Machine Diagram – Order Lifecycle 

08. Component Diagram 

09. Deployment Diagram 

10. Package Diagram 

#### **About the diagram spaces** 

Insert the corresponding generated diagram in each reserved area. The explanations describe the intended design; compare them with your actual diagrams and adjust any names or relationships that differ. 

Restaurant Ordering and Management System  |  3 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.1 Use Case Diagram** 

#### **Purpose** 

Shows who uses the system and what each user can do. 



<!-- Start of picture text -->
Diagram 1: Use Case Diagram<br>Restaurant Operations ERP Platform • Academic OOAD Specification Suite<br>System Boundary: Restaurant Operations ERP Platform<br>Customer Table Self-Service Core Session & Order Validation Restaurant Administration & Controls<br>Validates table & token UC-11: Validate Table & SessionCheck active dining session UC-27: Configure Restaurant ProfileHours, taxes, branding<br>UC-02: View Menu & Categories UC-12: Validate Stock & Prices<br>Filtered digital catalog Real-time menu validation UC-28: Manage Menu & Pricing<br>Accextend>> CRUD categories & items<br>Dine-In PatronCustomer UC-03: View Details & FlagsAllergen & modifier options UC-13: Create Order SnapshotPreserve prices & modifiers UC-29: Generate/Revoke QR CodesCryptographic table tokens Restaurant OvExecutive Adm<br>UC-04: Add & Modity Cart<br>Quantities, modifiers, notes UC-14: Dispatch Notifications<br>Real-time multi-screen push UC-30: Manage Staf & Permissions<br>UC-05: Place Dine-In Order Roles, access, shifts<br>Submits cart to kitchen<br>UC-06: Track Order Status Kitchen Display Operations (KDS) UC-31: Assign Tables to WaitersFloor section balancing<br>Real-time prep & delivery UC-15: View Incoming Queue<br>Real-üime KDS ticket feed<br>UC-07: Call Waiter / Service UC-32: Overrides & Cancelle<br>Assistance, water, cutlery Authorized manager actions<br>UC-16: Accept Order Ticket<br>Restaurant Mar<br>↑ UC-33: View Sales & AnalyticsRevenue, top items, peaks Sd<br>ling & Payment Processing Station codking status<br>UC-08: View Itemized Bill UC-34: Beconcile Payments & Audit<br>Taxes, charges & discounts UC-18: Mark tens/Order Ready Verify provider transactions<br>Floor Service StaffWaiter Instant UPI/Gateway chUC-09: Pay via Dynamic UC-19: Reject Order (Reason) UC-35: Record Offine Cash PaymentCashier terminal audit<br>Mandatory rejection note<br>UC-10: View Pig<br>Immediale menu disabing<br>Payment Gate<br><cExternal Syste<br>UC-21: View Assigned Tables<br>Section status grid<br>Cook / Station ChefKitchen Staff UC-22: View Ready QueueHot pickup pass tickets<br>UC-23: Resolve Service Calls<br>Acknowledge table requests<br>UC-24: Mark Out for DeliveryFood en route to table Notification Br<br>UC-25: Mark Order as Served<br>Cashier Table delivery confirmation<br><!-- End of picture text -->

_Figure 1: Use Case Diagram_ 

#### **Explanation** 

A customer scans a table QR code, views the menu, places an order, calls a waiter and pays. Kitchen staff manage preparation, waiters manage delivery and service calls, and the owner manages the restaurant and reports. The payment gateway supports online payment. 

#### **OOAD concepts demonstrated** 

Actors, system boundary, use cases and associations. Include and extend relationships are used only where appropriate. 

Restaurant Ordering and Management System  |  4 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.2 Class Diagram** 

#### **Purpose** 

Shows the main classes, their data, operations and relationships. 



<!-- Start of picture text -->
Diagram 2: Class Diagram<br>Restaurant Operations ERP Platfom - Acade mic OOAD Specification Suite<br>User & Staff Role Hierarchy (Inheritance & RBAC) estaurant, Table & Session Topology Menu, Category & Modifier Domain<br>User Restaurant Meru<br>Manager<br>QRCode<br>Owner<br>Waiter<br>Customer Cart & Core Order Lifecycle Billing, Settlement & Polymorphic Payment Strategy<br>Cart BillLineltem entStrategy<br>ServiceRequest<br>Inventory (Full ERP Expansion), Reports & Enumeration Metadata<br>Recipe OrderStatus PaymentStatus<br><!-- End of picture text -->

_Figure 2: Class Diagram_ 

#### **Explanation** 

The restaurant system can be represented using classes such as DiningTable, MenuItem, Order, OrderItem, Bill, Payment and ServiceRequest. An Order contains order items, and a table session connects orders to a dining table. Each class has its own responsibility. 

#### **OOAD concepts demonstrated** 

Classes, objects, encapsulation, abstraction, associations, composition and multiplicity. Inheritance and interfaces may be used where the design supports them. 

Restaurant Ordering and Management System  |  5 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.3 Sequence Diagram – Customer Places an Order** 

#### **Purpose** 

Shows how system objects communicate when a customer places an order. 



<!-- Start of picture text -->
Diagram 3: Customer Order Sequence<br>Restaurant Operations ERP Platform • Academic OOAD Specification Suite<br>Custome<<Actor> Custome<<Boun Table Q<<Control>> Menu Se<<Contr Cart Ser<<Contr Order Se<<Control>> <<Databa Notification Br<<cu>> Kichen<<Boun <<Boundary>>Waiter Dashboard<br>Phase 1: QR Scanning & Secure Table Identification<br>1. Scan physical QR code on Table 05<br>validateTable(token'SEC_TOK_05)<br>SELECT * FROM dining_<br>Phase 2: Published Menu Catalog Retrieval<br>4. getPublishedMenu(tableld=T05)<br>5. SELECT * FROM published_menu_view<br>Prase 3: Client Item Selection & Cart Assembly<br>Select Item 'Deluxe Pizza', modifier 'Extra Cheese', note 'Crispy<br>8. additemToCart(jtemid, qty=1, modifierlds=[EXTRA_CHEESE])<br>Phase 4: Order Submission, Atomic Snapshot & Real-Time Notification Fan-Out<br> Confirm & Tap Place Ord<br>10. $ubmitOrder(cartld, tableld=T05:, idempotencyKey=1DEM-88219)<br>11. validateAvailabilityAndPrices(tems)<br>AllthemsAalable(true)<br>12. BEGIN TRANSACTION; INSERT INTO orders (...); INSERT (NTO order_items (...;: COMMIT<br>13. publishOrderEvent(ORDER<br>14. WS: Push<br>15. WS: Push Order #1042 to Table<br><!-- End of picture text -->

#### **Explanation** 

The customer scans the QR code and the system validates the table. The customer selects food and confirms the cart. The server checks prices and availability, saves the order and sends updates to the kitchen, waiter and owner interfaces. The customer receives confirmation. 

#### **OOAD concepts demonstrated** 

Lifelines, messages, activation and alternative flows. The order is placed, not automatically accepted. 

Restaurant Ordering and Management System  |  6 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.4 Sequence Diagram – Kitchen and Waiter Workflow** 

#### **Purpose** 

Shows communication during food preparation and delivery. 



<!-- Start of picture text -->
Diagram 4: Kitchen & Waiter Workflow Sequence<br>emic OOAD Specification Suite<br><<Actor <<Boundary>> <<Contr <<Database>> <<Control>> <<Boundary>> <<Actor <<Boun <<Actor><br>Kitchen KitchenDisplay (KD Oreseervice Restaurant DB Notificaton Broker Waiter Dashboar Waiter Custome Custome<br>Phase 1: Ticket Review & Acceptance / Rejection Decision<br>1. Review inċoming ticket #1042 (Table #05, Deluxe Pizza)<br>Status updated to REJECTED<br>view ready queue, select Table w05 sicket<br>19. oe<br><!-- End of picture text -->

#### **Explanation** 

Kitchen staff receive and accept an order, begin preparation and mark it ready. The waiter receives the update, collects the food and marks it out for delivery and then served. The customer receives status updates throughout the process. 

#### **OOAD concepts demonstrated** 

Message passing, object interaction, event notifications and separation of staff responsibilities. 

Restaurant Ordering and Management System  |  7 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.5 Sequence Diagram – QR Payment** 

#### **Purpose** 

Shows how a customer pays a bill through a payment gateway. 



<!-- Start of picture text -->
Diagram 5: QR Payment Sequence<br>Restaurant Operations ERP Platform + Academic OOAD Specification Suite<br>Customer<<Actor>> Customer Interfa<<punr>> Bilag Sevice<<cuo>> Pamen<<Control>>Service Restaura<<Database>>ant DB Pamen<<External System:Gatewaylr Notificatiter)Bro<<Control>> O nerb<<Boung Waiter<<Bouncdary<br>Phase 1: Bill Aggregation & Itemized Calculation<br>1. Tap View Bill & Pay'<br>6. initiatePayment[billld=BILL-7701°,<br>authorizes with MPIN<br>10. Gateway performs int ettlement (NPCI / Visa)<br>Phase 4: Cryptographic Verification, Idempotency & Ledger Synchronization<br>alt [Webhook Outcome]<br>12. UPDATE payments SET status='FAILED' WHERE gateway_txn_id+/GTXN-998822<br>15. SELECT status FROM payments WHERE gateway_<br>status='SUCCESSFUL', verified_at=NOWO; UPDATE bils SET status=PAID'; COMMIT;<br>-broatehst(BILL_PAID', billld='BILL-7701', amount=$46.20)<br>Payment Successfulf Offical Receipt #REC-7701<br><!-- End of picture text -->

#### **Explanation** 

The system calculates the bill and requests a payment QR or link. The customer pays through the payment provider. The server verifies the provider confirmation before marking the bill paid. Pending or failed payments are not treated as successful. 

#### **OOAD concepts demonstrated** 

Interaction with external systems, alternative fragments, payment verification and duplicate-callback handling. 

Restaurant Ordering and Management System  |  8 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.6 Activity Diagram – Complete Ordering Workflow** 

#### **Purpose** 

Shows the sequence of activities from scanning the QR code to completing the visit. 



<!-- Start of picture text -->
Diagram 6: Complete Ordering Activity Diagram<br>rant Operations ERP Platform • Academic OOAD Specification Suite<br>Customer System (ERP Backend) Kitchen Staff Waiter Payment Gateway<br>Scan Table QR Code<br>vV e ay<br>& Add Food Items to Cart<br>Review Cart Breakdown<br>Stock & Price Integrity<br>ive Ticket on KDS Queue<br>& Live Tracking Screen<br>Update Status = REJECTED<br>ar . , deCook Food to Order<br>Tap Mark Served<br>QR Session<br><!-- End of picture text -->

_Figure 6: Activity Diagram – Complete Ordering Workflow_ 

#### **Explanation** 

The customer scans the QR, selects items and places an order. The kitchen prepares the food, the waiter delivers it, and the customer pays the bill. Decisions represent situations such as invalid QR codes, rejected orders or unsuccessful payments. 

#### **OOAD concepts demonstrated** 

Initial and final nodes, actions, decisions, merges and swimlanes for different responsibilities. 

Restaurant Ordering and Management System  |  9 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.7 State Machine Diagram – Order Lifecycle** 

#### **Purpose** 

Shows how an order changes its state during its lifetime. 



<!-- Start of picture text -->
Diagram 7: Order State Machine<br>Restaurant Operations ERP Platform • Academic OOAD Specification Suite<br>PLACED ACCEPTED PREPARING READY<br>/ display/Order ReadytoCus<br>jisManagerAuthorized]<br>ON_HOLD<br>REJECTED<br>OUT_FOR_DELIVERY<br>/ display/On the way toC<br>exit / recordTransitDuration)<br>CANCELLED<br>COMPLETED SERVED<br>do / teeOining TableCapacty) / display/ Enjoy Your MeaftoCustomer)<br>Academic OOAD Design Rule: Separation of Concerns<br>• The above models the of food items.<br>• It does NOT combine payment statuses (such as UNPAID, PENDING, PAID, REFUNDED) into the Order state.<br>• Financial billing and payment settlements are governed by independent domain entities: and .<br>• UNPAID  PAYMENT_PENDING  PAID (or REFUNDED)<br>• INITIATED  PENDING  SUCCESSFUL (or FAILED / REFUNDED)<br>• An order moves to only when its physical state is AND the associated is verified .<br>• Moving directly from to is strictly forbidden by state machine validation rules.<br><!-- End of picture text -->

_Figure 7: State Machine Diagram – Order Lifecycle_ 

#### **Explanation** 

An order starts as Placed, then moves to Accepted, Preparing, Ready, Out for Delivery and Served. It may be closed as Completed according to the restaurant policy. Rejected or Cancelled states handle permitted exceptions. Payment status is tracked separately. 

#### **OOAD concepts demonstrated** 

States, events, transitions and guards. Only valid state changes are permitted. 

Restaurant Ordering and Management System  |  10 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.8 Component Diagram** 

#### **Purpose** 

Shows the major software components and how they depend on each other. 



<!-- Start of picture text -->
Diagram 8: Component Diagram<br>Restaurant Operations ERP Platform · Academic OOAD Specification Suite<br>1. Client Presentation Tier (Responsive Web & Mobile PWAs)<br>巴<br>Customer Mobile PWA Waiter Floor Dashboard Owner/Manager Portal Cashier POS Terminal<br>2. API Gateway & Security Perimeter Tier<br>巴<br>API Gateway & Reverse Proxy Authentication & RBAC Component<br>3. Core ERP Business Services Domain Tier<br>巴<br>Table & QR Management Onth Cart & Order Processing O Kitchen Workflow Service<br>Billing & Settlement Oing Payment Adapter Service -Time Notification Broker WaiterService Waiter Floor Service<br>Analytics & Reporting Engine Inventory & Recipe Engine<br>4. Data Persistenc & ACID Transactional Storage Tier 5. External Ecosystem & Third-Party Integrations<br>Data Access & ORM Component Relational Database Server (PostgreSQL 16) Payment Gateway Providerin(Razorpay I Stripe / UPI)<br><cACID Ledger & Event Logs>><br><!-- End of picture text -->

_Figure 8: Component Diagram_ 

#### **Explanation** 

Customer, kitchen, waiter and owner interfaces communicate with backend modules for orders, menu, tables, billing, notifications and reporting. The backend uses a database and communicates with the external payment gateway. 

#### **OOAD concepts demonstrated** 

Components, interfaces, dependencies, modularity and separation of concerns. 

Restaurant Ordering and Management System  |  11 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.9 Deployment Diagram** 

#### **Purpose** 

Shows where the software runs and how devices connect. 



<!-- Start of picture text -->
Diagram 9: Deployment Diagram<br>Restaurant Operations ERP Platform · Academic OOAD Specification Suite<br>Mobile Web Browser (OS Satari / Android Chrome) HTTPS (TLS 1.3 / Port 443)<br>Customer_Ordering_PWA.html / .js<br>Restaurant Application Server Cluster<br>Waiter Mobile I Tablet Node.js 22 LTS / Container Runtime (Docker)<br>Mobile Browser / Dedicated Tablet Web Shell Restaurant_ERP_REST_APL.service<br>Waiter_Floor_Dashboard.js Payment Gateway Cloud Platform<br>WebSocket_Realtime_Broker.service<br>Payment Processing Engine (Razorpay / Stripe)<br>Payment_Webhook Adapter.service Dynamic_QR Generation API<br>Kitchen Display Terminal<br>Touchscreen Kitchen Display Web Shell<br>Background_Report_Worker.service Webhook_Notification_Dispatcher<br>Recipe_Inventory_Deduction.service<br>Owner / Manager PC<br>Desktop Browser (Chrome / Edge I Safari) HTTPS (RES) Encrypted Connection Pool<br>Owner_ERP_Management_Portal.js<br>Restaurant Relational Database Server<br>PostgreSQL 16 Enterprise RDBMS Engine<br>Cashier POS Workstation aurant_Operations_Schema.sqlln(ACID Relational Tables &amp; Inde<br>Desktop POS Browser / Counter Terminal HTTPS (Port 43)<br>Cashier_Terminal Ap.js Audit_Logs_And_Status_Events.sql<br><!-- End of picture text -->

_Figure 9: Deployment Diagram_ 

#### **Explanation** 

Customers use mobile browsers, waiters use phones or tablets, kitchen staff use a display and owners use a computer or tablet. These devices connect to the web application and backend server, which access the database and payment provider. 

#### **OOAD concepts demonstrated** 

Nodes, execution environments, deployed artifacts and communication paths. 

Restaurant Ordering and Management System  |  12 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **3.10 Package Diagram** 

#### **Purpose** 

Shows how related classes and modules are grouped. 



<!-- Start of picture text -->
Diagram 10: Package Diagram<br>Restaurant Operations ERP Platform · Academic OOAD Specification Suite<br>UserManagement RestaurantManagement TableAndQRManagement MenuManagement InventoryManagement<br>• User <cabstract>> • Restaurant • DiningTable • InventoryIten<br>• Staff ccabstract>>• Waiter, KitchenStaffManager, Owner  OperatingHoursTaxAndChargePolicy• RestaurantConfig binds • QRCode (CryptoToken)• FloorSection ModifierGroup • Recipe (8OM)<br> Cashier, UserRole Auditsettings Tablestatus (Enum)  ModifierOption<br>• KitchenStation (Enum)<br>deducts stock<br>CustomerOrdering KitchenManagement WaiterManagement<br>• cart • KitchenQueue • WaiterAssignnent<br>• CartIten • Floorüridcard<br>• ItenSelectionRule• CustomerSession PrepstationnoutingTicketPriority • ServiceRequest• ReadyQueue<br>publishes order state<br>BillingAndPayments AnalyticsAndReporting NotificationManagement<br>·BillLineIten·Bill• Payment nregtes revenue • SalesReport• ItenPerformanceteport• PeakHourAnalytics • NotificationEvent• RealtimeBroadcaster• WebßocketChannel<br>CategoryRevenuet • ChannelType (Enum)<br>IPaymentStrategy <<interface>> • AuditLogLedger •SoundAlertDispatcher<br>OnlineQRPayment<br> CashPayment<br>• CardTerminalPayment<br>Architectural Principles Demonstrated by Package Model:<br>Each package encapsulates a single bounded business context (e.g., TableAndQRManagement manages table sessions and cryptographic tokens independently of payment logic).<br>Foundation Packages (Row 1)  Transactional Workflow Core (Row 2)  Financial Sttlement, Real-Time Distribution & Executive Reporting (Row 3).<br><!-- End of picture text -->

_Figure 10: Package Diagram_ 

#### **Explanation** 

The system can be organized into packages such as user management, menu management, table and QR management, ordering, kitchen, waiter services, billing and reporting. Each package handles related responsibilities. 

#### **OOAD concepts demonstrated** 

Packages, dependencies, high cohesion and low coupling. 

Restaurant Ordering and Management System  |  13 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **4. Object-oriented concepts** 

#### **Encapsulation** 

Keep object data protected and change it through defined methods, such as updating an order status. 

#### **Abstraction** 

Expose only necessary operations, such as a payment interface, while hiding provider-specific details. 

#### **Inheritance** 

A specialized class may inherit common behavior from a parent class when there is a genuine IS-A relationship. 

#### **Polymorphism** 

Different implementations of a common payment interface can handle different payment methods. 

#### **Association** 

A waiter may be assigned to dining tables; the objects can exist independently. 

#### **Aggregation** 

A whole groups independently existing parts, where that relationship is appropriate in the actual model. 

#### **Composition** 

An order owns its order-item records; the items belong to that order. 

#### **Multiplicity** 

Shows how many objects participate in a relationship, such as one order having one or more order items. 

#### **Message passing** 

Objects communicate by calling operations or sending events, such as notifying the waiter when food is ready. 

#### **High cohesion and low coupling** 

Each module has a focused responsibility and depends on other modules only through necessary interfaces. 

Restaurant Ordering and Management System  |  14 

OBJECT ORIENTED ANALYSIS AND DESIGN  /  CASE STUDY 

## **5. Conclusion** 

The QR-Based Restaurant Ordering and Management System provides a single platform for customer ordering, kitchen preparation, waiter service, payments and owner reporting. The UML models help us understand the system before writing code. The use case diagram identifies user requirements, the class diagram defines the object structure, and the sequence, activity and state machine diagrams explain system behavior. Component, deployment and package diagrams describe how the software is organized and deployed. 

Object-oriented analysis and design makes the system easier to understand, develop, maintain and extend. The proposed design can later support additional ERP features such as inventory management and purchasing. 

#### **References** 

1. Restaurant ERP – Problem Statement and Proposed Solution (project requirements document). 

2. UML diagrams generated for the project (insert the final diagrams in Section 3). 

Restaurant Ordering and Management System  |  15 

