-- RestoOS Flyway V8 Migration: Preparation Issues, Served-By Attribution & Waiter Delivery Claims
-- Owner: Bhavin (EXEC-04 / T-04.2)
-- Purpose: Separate PreparationIssue tracking (Q-P2-03), served_by audit on order_items,
--          and DeliveryClaim / DeliveryClaimItem concurrency-safe pickup claims (Q-P2-06, ADR-006).

ALTER TABLE order_items
    ADD COLUMN served_by BIGINT,
    ADD COLUMN served_at TIMESTAMPTZ;

CREATE INDEX idx_order_items_status ON order_items (item_status);
CREATE INDEX idx_orders_status_placed ON orders (status, placed_at ASC);

CREATE TABLE preparation_issues (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id       UUID        NOT NULL UNIQUE,
    order_id        BIGINT      NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    order_item_id   BIGINT      REFERENCES order_items (id) ON DELETE RESTRICT,
    issue_type      VARCHAR(40) NOT NULL,
    reason          TEXT        NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    reported_by     BIGINT      NOT NULL,
    resolved_by     BIGINT,
    resolution_note TEXT,
    resolved_at     TIMESTAMPTZ,
    version         BIGINT      NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_prep_issue_type CHECK (issue_type IN (
        'OUT_OF_STOCK', 'EQUIPMENT_DELAY', 'INGREDIENT_SHORTAGE', 'SPECIAL_REQUEST_CONFLICT', 'OTHER'
    )),
    CONSTRAINT chk_prep_issue_status CHECK (status IN ('OPEN', 'RESOLVED', 'CANCELLED'))
);

CREATE INDEX idx_prep_issues_order_status ON preparation_issues (order_id, status);
CREATE INDEX idx_prep_issues_item_status ON preparation_issues (order_item_id, status);

CREATE TABLE delivery_claims (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id        UUID         NOT NULL UNIQUE,
    order_id         BIGINT       NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    table_session_id BIGINT       NOT NULL REFERENCES table_sessions (id) ON DELETE RESTRICT,
    dining_table_id  BIGINT       NOT NULL,
    waiter_id        BIGINT       NOT NULL,
    waiter_name      VARCHAR(120) NOT NULL,
    status           VARCHAR(20)  NOT NULL DEFAULT 'CLAIMED',
    release_reason   VARCHAR(255),
    claimed_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    released_at      TIMESTAMPTZ,
    completed_at     TIMESTAMPTZ,
    version          BIGINT       NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_delivery_claim_status CHECK (status IN ('CLAIMED', 'COMPLETED', 'RELEASED'))
);

CREATE INDEX idx_delivery_claims_waiter_status ON delivery_claims (waiter_id, status, claimed_at ASC);
CREATE INDEX idx_delivery_claims_order_status ON delivery_claims (order_id, status);

CREATE TABLE delivery_claim_items (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    delivery_claim_id BIGINT      NOT NULL REFERENCES delivery_claims (id) ON DELETE CASCADE,
    order_item_id     BIGINT      NOT NULL REFERENCES order_items (id) ON DELETE RESTRICT,
    status            VARCHAR(20) NOT NULL DEFAULT 'CLAIMED',
    served_at         TIMESTAMPTZ,
    released_at       TIMESTAMPTZ,
    version           BIGINT      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_delivery_claim_item_status CHECK (status IN ('CLAIMED', 'SERVED', 'RELEASED'))
);

-- Critical concurrency guard (ADR-006): two waiters can never hold an active claim on the same OrderItem
CREATE UNIQUE INDEX uq_active_claim_per_order_item
    ON delivery_claim_items (order_item_id)
    WHERE status = 'CLAIMED';

CREATE INDEX idx_delivery_claim_items_claim ON delivery_claim_items (delivery_claim_id);
