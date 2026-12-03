-- RestoOS Flyway V6 Migration: Waiter Service Requests & Persistent Audit Ledger
-- Owner: Bhavin (EXEC-03 / T-03.2)
-- Purpose: Customer waiter calls with rate-limiting support (FR-014) and PostgreSQL audit_events (FR-026, OWN-18).

CREATE TABLE service_requests (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id        UUID        NOT NULL UNIQUE,
    table_session_id BIGINT      NOT NULL REFERENCES table_sessions (id) ON DELETE RESTRICT,
    dining_table_id  BIGINT      NOT NULL,
    table_code       VARCHAR(32) NOT NULL,
    request_type     VARCHAR(30) NOT NULL,
    note             VARCHAR(255),
    status           VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    acknowledged_by  BIGINT,
    acknowledged_at  TIMESTAMPTZ,
    resolved_by      BIGINT,
    resolved_at      TIMESTAMPTZ,
    version          BIGINT      NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_service_request_type CHECK (request_type IN ('CALL_WAITER', 'WATER_REFILL', 'CUTLERY', 'BILL_ASSISTANCE', 'OTHER')),
    CONSTRAINT chk_service_request_status CHECK (status IN ('PENDING', 'ACKNOWLEDGED', 'RESOLVED'))
);

CREATE INDEX idx_service_requests_session_created ON service_requests (table_session_id, created_at DESC);
CREATE INDEX idx_service_requests_status ON service_requests (status, created_at ASC);

CREATE TABLE audit_events (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actor_type  VARCHAR(20) NOT NULL,
    actor_id    BIGINT,
    action      VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id   VARCHAR(64),
    before_json JSONB,
    after_json  JSONB,
    reason      TEXT,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_audit_actor_type CHECK (actor_type IN ('STAFF', 'CUSTOMER', 'SYSTEM', 'WEBHOOK'))
);

CREATE INDEX idx_audit_entity_time ON audit_events (entity_type, entity_id, occurred_at DESC);
CREATE INDEX idx_audit_occurred_at ON audit_events (occurred_at DESC);
CREATE INDEX idx_audit_action ON audit_events (action);
