-- RestoOS Flyway V4 Migration: Dining & Customer Sessions
-- Owner: Ansh (EXEC-02 / T-02.3)
-- Purpose: Staff-opened TableSessions, 15m HMAC-SHA256 Join Codes, and single-customer isolation.

CREATE TABLE table_sessions (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id             UUID         NOT NULL UNIQUE,
    dining_table_id       BIGINT       NOT NULL,
    table_code            VARCHAR(32)  NOT NULL,
    status                VARCHAR(32)  NOT NULL,
    join_code_hash        VARCHAR(64),
    join_code_expires_at  TIMESTAMPTZ,
    join_code_used_at     TIMESTAMPTZ,
    join_attempt_count    INTEGER      NOT NULL DEFAULT 0,
    opened_by_staff_id    BIGINT       NOT NULL,
    opened_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    closed_by_staff_id    BIGINT,
    closed_at             TIMESTAMPTZ,
    version               BIGINT       NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_table_session_status CHECK (status IN ('OPEN', 'BILL_REQUESTED', 'CLOSED')),
    CONSTRAINT chk_join_attempt_non_negative CHECK (join_attempt_count >= 0)
);

-- Critical invariant (DEC-009): Only one active dining session per physical table
CREATE UNIQUE INDEX uq_table_one_active_session
    ON table_sessions (dining_table_id)
    WHERE status IN ('OPEN', 'BILL_REQUESTED');

CREATE INDEX idx_table_sessions_status ON table_sessions (status);

CREATE TABLE customer_sessions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID         NOT NULL UNIQUE,
    table_session_id     BIGINT       NOT NULL REFERENCES table_sessions (id) ON DELETE RESTRICT,
    session_token_hash   VARCHAR(64)  NOT NULL UNIQUE,
    status               VARCHAR(32)  NOT NULL,
    joined_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    revoked_at           TIMESTAMPTZ,
    revoked_by_staff_id  BIGINT,
    revoke_reason        VARCHAR(255),
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_customer_session_status CHECK (status IN ('ACTIVE', 'REVOKED', 'CLOSED'))
);

-- Critical invariant (DEC-009): Only one active ordering customer per dining session
CREATE UNIQUE INDEX uq_session_one_active_customer
    ON customer_sessions (table_session_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_customer_sessions_token_hash ON customer_sessions (session_token_hash);

