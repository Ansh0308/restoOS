-- RestoOS Flyway V5 Migration: Cart Items, Orders, Immutable Item Snapshots & Status Events
-- Owner: Ansh (EXEC-03 / T-03.1)

CREATE TABLE cart_items (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    table_session_id      BIGINT         NOT NULL REFERENCES table_sessions (id) ON DELETE RESTRICT,
    menu_item_id          BIGINT         NOT NULL REFERENCES menu_items (id) ON DELETE RESTRICT,
    quantity              INTEGER        NOT NULL,
    special_instructions  VARCHAR(255),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_cart_session_item UNIQUE (table_session_id, menu_item_id),
    CONSTRAINT chk_cart_qty_positive CHECK (quantity > 0 AND quantity <= 50)
);

CREATE TABLE orders (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id             UUID           NOT NULL UNIQUE,
    order_number          VARCHAR(32)    NOT NULL UNIQUE,
    table_session_id      BIGINT         NOT NULL REFERENCES table_sessions (id) ON DELETE RESTRICT,
    dining_table_id       BIGINT         NOT NULL REFERENCES dining_tables (id) ON DELETE RESTRICT,
    idempotency_key       VARCHAR(128)   NOT NULL,
    status                VARCHAR(32)    NOT NULL,
    subtotal_amount       NUMERIC(12, 2) NOT NULL,
    special_instructions  VARCHAR(500),
    cancel_reason         VARCHAR(255),
    placed_at             TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    accepted_at           TIMESTAMPTZ,
    cancelled_at          TIMESTAMPTZ,
    version               BIGINT         NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_order_idempotency UNIQUE (table_session_id, idempotency_key),
    CONSTRAINT chk_order_status CHECK (status IN ('PLACED', 'ACCEPTED', 'PREPARING', 'READY', 'SERVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT chk_order_subtotal_non_negative CHECK (subtotal_amount >= 0)
);

CREATE INDEX idx_orders_session_placed ON orders (table_session_id, placed_at DESC);

CREATE TABLE order_items (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id              BIGINT         NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    menu_item_id          BIGINT         NOT NULL REFERENCES menu_items (id) ON DELETE RESTRICT,
    item_name_snapshot    VARCHAR(160)   NOT NULL,
    unit_price_snapshot   NUMERIC(12, 2) NOT NULL,
    quantity              INTEGER        NOT NULL,
    line_total_snapshot   NUMERIC(12, 2) NOT NULL,
    item_status           VARCHAR(32)    NOT NULL,
    special_instructions  VARCHAR(255),
    version               BIGINT         NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_order_item_status CHECK (item_status IN ('PLACED', 'ACCEPTED', 'PREPARING', 'READY', 'SERVED', 'REJECTED', 'CANCELLED')),
    CONSTRAINT chk_order_item_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_order_item_price_non_negative CHECK (unit_price_snapshot >= 0 AND line_total_snapshot >= 0)
);

CREATE INDEX idx_order_items_order ON order_items (order_id);

CREATE TABLE order_status_events (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    order_id              BIGINT       NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    from_status           VARCHAR(32),
    to_status             VARCHAR(32)  NOT NULL,
    actor_type            VARCHAR(32)  NOT NULL,
    actor_id              BIGINT,
    reason                VARCHAR(255),
    occurred_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_order_status_events_order ON order_status_events (order_id, occurred_at ASC);

