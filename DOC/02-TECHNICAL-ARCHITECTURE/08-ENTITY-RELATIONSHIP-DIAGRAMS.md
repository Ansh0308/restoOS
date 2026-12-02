# Entity Relationship Diagrams — RestoOS

**Document Status:** `DESIGNED` — `REVIEW REQUIRED`  
**Last Updated:** 2026-12-02  

---

## 1. Overall MVP Entity Relationship Diagram
*Editable source:* [mvp-overall.mmd](./DIAGRAMS/ERD/mvp-overall.mmd)

```mermaid
erDiagram
    DINING_TABLES ||--o{ TABLE_QR_IDENTITIES : "has"
    DINING_TABLES ||--o{ TABLE_SESSIONS : "hosts"
    TABLE_SESSIONS ||--o{ CUSTOMER_SESSIONS : "binds"
    TABLE_SESSIONS ||--o{ ORDERS : "contains"
    TABLE_SESSIONS ||--o{ SERVICE_REQUESTS : "raises"
    TABLE_SESSIONS ||--o| BILLS : "settles"
    MENU_CATEGORIES ||--o{ MENU_ITEMS : "groups"
    ORDERS ||--|{ ORDER_ITEMS : "composes"
    ORDERS ||--|{ ORDER_STATUS_EVENTS : "logs"
    ORDERS ||--o{ PREPARATION_ISSUES : "flags"
    BILLS ||--|{ BILL_LINES : "details"
    BILLS ||--o{ PAYMENT_ATTEMPTS : "receives"
    PAYMENT_ATTEMPTS ||--o{ REFUNDS : "linked_to"
```

## 2. Identity & Permissions ERD
```mermaid
erDiagram
    STAFF_USERS {
        bigint id PK
        uuid public_id UK
        varchar username UK
        varchar role
        boolean is_active
    }
    AUDIT_EVENTS {
        bigint id PK
        bigint actor_id FK
        varchar action
        timestamptz occurred_at
    }
    STAFF_USERS ||--o{ AUDIT_EVENTS : "performs"
```

## 3. Restaurant, Menu & Table Management ERD
```mermaid
erDiagram
    RESTAURANT_PROFILES {
        bigint id PK
        varchar name
        char currency
        varchar timezone
    }
    DINING_AREAS ||--o{ DINING_TABLES : "contains"
    DINING_TABLES ||--o{ TABLE_QR_IDENTITIES : "assigned"
    MENU_CATEGORIES ||--o{ MENU_ITEMS : "categorises"
    MENU_ITEMS ||--o{ MODIFIER_GROUPS : "has"
    MODIFIER_GROUPS ||--o{ MODIFIER_OPTIONS : "offers"
```

## 4. Dining Sessions & Order Management ERD
```mermaid
erDiagram
    TABLE_SESSIONS {
        bigint id PK
        bigint dining_table_id FK
        varchar status
        varchar join_code_hash
    }
    CUSTOMER_SESSIONS {
        bigint id PK
        bigint table_session_id FK
        varchar session_token_hash UK
        varchar status
    }
    ORDERS {
        bigint id PK
        varchar order_number UK
        bigint table_session_id FK
        varchar status
        varchar idempotency_key
        numeric subtotal
    }
    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint menu_item_id FK
        numeric unit_price_snapshot
        int quantity
        varchar status
    }
    TABLE_SESSIONS ||--o{ CUSTOMER_SESSIONS : "authorises_1_active"
    TABLE_SESSIONS ||--o{ ORDERS : "aggregates"
    ORDERS ||--|{ ORDER_ITEMS : "owns"
```

## 5. Kitchen, Waiter & Service-Request ERD
```mermaid
erDiagram
    ORDERS ||--o{ PREPARATION_ISSUES : "reports"
    ORDER_ITEMS ||--o{ PREPARATION_ISSUES : "affects"
    ORDERS ||--o{ DELIVERY_CLAIMS : "coordinates"
    DELIVERY_CLAIMS ||--|{ DELIVERY_CLAIM_ITEMS : "collects"
    ORDER_ITEMS ||--o{ DELIVERY_CLAIM_ITEMS : "claimed_by"
    STAFF_USERS ||--o{ DELIVERY_CLAIMS : "claims"
    TABLE_SESSIONS ||--o{ SERVICE_REQUESTS : "requests"
    STAFF_USERS ||--o{ SERVICE_REQUESTS : "resolves"
```

## 6. Billing, Payment & Refund ERD
```mermaid
erDiagram
    BILLS ||--|{ BILL_LINES : "itemises"
    BILLS ||--o{ PAYMENT_ATTEMPTS : "collects"
    PAYMENT_ATTEMPTS ||--o{ REFUNDS : "refunds"
    WEBHOOK_EVENTS {
        bigint id PK
        varchar provider
        varchar provider_event_id UK
        boolean signature_valid
    }
```

## 7. Audit & Notification ERD
```mermaid
erDiagram
    AUDIT_EVENTS {
        bigint id PK
        varchar actor_type
        bigint actor_id
        varchar entity_type
        varchar entity_id
        jsonb before_json
        jsonb after_json
    }
    ORDER_STATUS_EVENTS {
        bigint id PK
        bigint order_id FK
        varchar from_status
        varchar to_status
        timestamptz occurred_at
    }
```

## 8. Future Inventory & Purchasing ERD *(Phase 3)*
```mermaid
erDiagram
    UNITS_OF_MEASURE ||--o{ INVENTORY_ITEMS : "measures"
    MENU_ITEMS ||--o{ RECIPES : "defined_by"
    RECIPES ||--|{ RECIPE_VERSIONS : "versions"
    RECIPE_VERSIONS ||--|{ RECIPE_INGREDIENTS : "requires"
    INVENTORY_ITEMS ||--o{ RECIPE_INGREDIENTS : "used_in"
    INVENTORY_ITEMS ||--o{ STOCK_MOVEMENTS : "tracks"
    INVENTORY_ITEMS ||--o{ STOCK_RESERVATIONS : "reserves"
    VENDORS ||--o{ PURCHASE_ORDERS : "supplies"
    PURCHASE_ORDERS ||--|{ PURCHASE_ORDER_LINES : "lines"
    PURCHASE_ORDERS ||--o{ GOODS_RECEIPTS : "receives"
```

## 9. Future Expense, Cash & Staff-Shift ERD *(Phase 3)*
```mermaid
erDiagram
    STAFF_USERS ||--o{ STAFF_SHIFTS : "works"
    STAFF_USERS ||--o{ CASH_SESSIONS : "opens_closes"
    STAFF_USERS ||--o{ EXPENSES : "records"
```

