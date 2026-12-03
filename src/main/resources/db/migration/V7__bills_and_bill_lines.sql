-- RestoOS Flyway V7 Migration: Combined Bills & Bill Lines
-- Owner: Trith (EXEC-03 / T-03.3)
-- Purpose: Combined session billing with BigDecimal precision, bill_version guard (ADR-009), and SETTLED_ZERO support.

CREATE TABLE bills (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID           NOT NULL UNIQUE,
    table_session_id     BIGINT         NOT NULL UNIQUE REFERENCES table_sessions (id) ON DELETE RESTRICT,
    status               VARCHAR(25)    NOT NULL,
    subtotal             NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    discount_amount      NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    service_charge       NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    tax_amount           NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    rounding_adjustment  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    total_amount         NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    bill_version         BIGINT         NOT NULL DEFAULT 1,
    paid_at              TIMESTAMPTZ,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_bill_status CHECK (status IN (
        'UNPAID', 'PAYMENT_PENDING', 'PAID', 'SETTLED_ZERO', 'PARTIALLY_REFUNDED', 'REFUNDED'
    )),
    CONSTRAINT chk_bill_amounts_non_negative CHECK (
        subtotal >= 0 AND discount_amount >= 0 AND service_charge >= 0 AND tax_amount >= 0 AND total_amount >= 0
    )
);

CREATE INDEX idx_bills_status ON bills (status);

CREATE TABLE bill_lines (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    bill_id        BIGINT         NOT NULL REFERENCES bills (id) ON DELETE CASCADE,
    order_id       BIGINT         NOT NULL,
    order_item_id  BIGINT         NOT NULL,
    description    VARCHAR(160)   NOT NULL,
    quantity       INTEGER        NOT NULL,
    unit_price     NUMERIC(12, 2) NOT NULL,
    line_total     NUMERIC(12, 2) NOT NULL,
    CONSTRAINT chk_bill_line_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_bill_line_amounts_non_negative CHECK (unit_price >= 0 AND line_total >= 0)
);

CREATE INDEX idx_bill_lines_bill ON bill_lines (bill_id);

