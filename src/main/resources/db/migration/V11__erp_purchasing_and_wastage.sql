-- RestoOS Flyway V11 Migration: Phase 3 ERP Purchasing, Vendors, Goods Receipts, Wastage & Stock Adjustments
-- Owner: Bhavin (EXEC-06 / T-06.2)
-- Dependencies: Builds on V1..V9 (and pairs with Ansh's V10 inventory schema when merged in sequence).

CREATE TABLE vendors (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID         NOT NULL UNIQUE,
    name           VARCHAR(120) NOT NULL UNIQUE,
    contact_person VARCHAR(120),
    phone          VARCHAR(32),
    email          VARCHAR(120),
    gst_number     VARCHAR(32),
    address        VARCHAR(255),
    payment_terms  VARCHAR(120),
    is_active      BOOLEAN      NOT NULL DEFAULT TRUE,
    version        BIGINT       NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_vendors_active_name ON vendors (is_active, name);

CREATE TABLE purchase_orders (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id              UUID           NOT NULL UNIQUE,
    po_number              VARCHAR(32)    NOT NULL UNIQUE,
    vendor_id              BIGINT         NOT NULL REFERENCES vendors (id) ON DELETE RESTRICT,
    status                 VARCHAR(25)    NOT NULL DEFAULT 'DRAFT',
    expected_delivery_date DATE,
    notes                  VARCHAR(500),
    total_estimated_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ordered_by_staff_id    BIGINT,
    ordered_at             TIMESTAMPTZ,
    cancelled_by_staff_id  BIGINT,
    cancelled_at           TIMESTAMPTZ,
    cancel_reason          VARCHAR(255),
    version                BIGINT         NOT NULL DEFAULT 0,
    created_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_po_status CHECK (status IN ('DRAFT', 'ORDERED', 'PARTIALLY_RECEIVED', 'RECEIVED', 'CANCELLED')),
    CONSTRAINT chk_po_total_non_negative CHECK (total_estimated_amount >= 0)
);

CREATE INDEX idx_purchase_orders_vendor_status ON purchase_orders (vendor_id, status);
CREATE INDEX idx_purchase_orders_created ON purchase_orders (created_at DESC);

CREATE TABLE purchase_order_lines (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    purchase_order_id    BIGINT         NOT NULL REFERENCES purchase_orders (id) ON DELETE CASCADE,
    inventory_item_id    BIGINT         NOT NULL,
    item_name_snapshot   VARCHAR(160)   NOT NULL,
    unit_symbol_snapshot VARCHAR(32)    NOT NULL,
    ordered_qty          NUMERIC(12, 3) NOT NULL,
    received_qty         NUMERIC(12, 3) NOT NULL DEFAULT 0.000,
    unit_cost            NUMERIC(12, 2) NOT NULL,
    line_total           NUMERIC(12, 2) NOT NULL,
    version              BIGINT         NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_pol_ordered_positive CHECK (ordered_qty > 0),
    CONSTRAINT chk_pol_received_bounds CHECK (received_qty >= 0 AND received_qty <= ordered_qty),
    CONSTRAINT chk_pol_costs_non_negative CHECK (unit_cost >= 0 AND line_total >= 0)
);

CREATE INDEX idx_pol_order ON purchase_order_lines (purchase_order_id);

CREATE TABLE goods_receipts (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID           NOT NULL UNIQUE,
    grn_number           VARCHAR(32)    NOT NULL UNIQUE,
    purchase_order_id    BIGINT         NOT NULL REFERENCES purchase_orders (id) ON DELETE RESTRICT,
    vendor_id            BIGINT         NOT NULL REFERENCES vendors (id) ON DELETE RESTRICT,
    invoice_reference    VARCHAR(80),
    total_received_cost  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    received_by_staff_id BIGINT         NOT NULL,
    received_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    notes                VARCHAR(500),
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_grn_total_non_negative CHECK (total_received_cost >= 0)
);

CREATE INDEX idx_grn_po_received ON goods_receipts (purchase_order_id, received_at DESC);

CREATE TABLE goods_receipt_lines (
    id                     BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    goods_receipt_id       BIGINT         NOT NULL REFERENCES goods_receipts (id) ON DELETE RESTRICT,
    purchase_order_line_id BIGINT         NOT NULL REFERENCES purchase_order_lines (id) ON DELETE RESTRICT,
    inventory_item_id      BIGINT         NOT NULL,
    item_name_snapshot     VARCHAR(160)   NOT NULL,
    unit_symbol_snapshot   VARCHAR(32)    NOT NULL,
    received_qty           NUMERIC(12, 3) NOT NULL,
    unit_cost              NUMERIC(12, 2) NOT NULL,
    line_cost              NUMERIC(12, 2) NOT NULL,
    created_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_grn_line_qty_positive CHECK (received_qty > 0),
    CONSTRAINT chk_grn_line_costs_non_negative CHECK (unit_cost >= 0 AND line_cost >= 0)
);

CREATE INDEX idx_grn_lines_receipt ON goods_receipt_lines (goods_receipt_id);

CREATE TABLE wastage_logs (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID           NOT NULL UNIQUE,
    inventory_item_id    BIGINT         NOT NULL,
    item_name_snapshot   VARCHAR(160)   NOT NULL,
    unit_symbol_snapshot VARCHAR(32)    NOT NULL,
    quantity             NUMERIC(12, 3) NOT NULL,
    estimated_unit_cost  NUMERIC(12, 2) NOT NULL,
    estimated_cost_loss  NUMERIC(12, 2) NOT NULL,
    reason_code          VARCHAR(40)    NOT NULL,
    notes                VARCHAR(500)   NOT NULL,
    recorded_by_staff_id BIGINT         NOT NULL,
    occurred_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_wastage_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_wastage_costs_non_negative CHECK (estimated_unit_cost >= 0 AND estimated_cost_loss >= 0),
    CONSTRAINT chk_wastage_reason CHECK (reason_code IN ('SPOILAGE', 'PREPARATION_ERROR', 'EXPIRED', 'SPILLAGE', 'OTHER'))
);

CREATE INDEX idx_wastage_occurred_at ON wastage_logs (occurred_at DESC);
CREATE INDEX idx_wastage_item ON wastage_logs (inventory_item_id, occurred_at DESC);

CREATE TABLE stock_adjustments (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id             UUID           NOT NULL UNIQUE,
    inventory_item_id     BIGINT         NOT NULL,
    item_name_snapshot    VARCHAR(160)   NOT NULL,
    unit_symbol_snapshot  VARCHAR(32)    NOT NULL,
    quantity_delta        NUMERIC(12, 3) NOT NULL,
    estimated_unit_cost   NUMERIC(12, 2) NOT NULL,
    estimated_cost_impact NUMERIC(12, 2) NOT NULL,
    adjustment_type       VARCHAR(40)    NOT NULL,
    reason                VARCHAR(500)   NOT NULL,
    adjusted_by_staff_id  BIGINT         NOT NULL,
    occurred_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_stock_adj_non_zero CHECK (quantity_delta <> 0),
    CONSTRAINT chk_stock_adj_unit_cost CHECK (estimated_unit_cost >= 0),
    CONSTRAINT chk_stock_adj_type CHECK (adjustment_type IN ('AUDIT_SURPLUS', 'AUDIT_SHRINKAGE', 'DAMAGE_WRITE_OFF', 'OPENING_BALANCE'))
);

CREATE INDEX idx_stock_adjustments_occurred_at ON stock_adjustments (occurred_at DESC);
