-- RestoOS Flyway V9 Migration: Payment Attempts, Webhook Idempotency & Refunds
-- Owner: Trith (EXEC-05 / T-05.1)
-- Purpose: Razorpay & cash payment tracking, raw-body webhook deduplication, and linked refunds.

CREATE TABLE payment_attempts (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id                UUID           NOT NULL UNIQUE,
    bill_id                  BIGINT         NOT NULL REFERENCES bills (id) ON DELETE RESTRICT,
    bill_version_at_creation BIGINT         NOT NULL,
    method                   VARCHAR(20)    NOT NULL,
    provider                 VARCHAR(20)    NOT NULL,
    gateway_order_id         VARCHAR(80),
    gateway_payment_id       VARCHAR(80),
    amount                   NUMERIC(12, 2) NOT NULL,
    currency                 VARCHAR(3)     NOT NULL DEFAULT 'INR',
    status                   VARCHAR(40)    NOT NULL,
    failure_reason           VARCHAR(255),
    recorded_by              BIGINT,
    created_at               TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    verified_at              TIMESTAMPTZ,
    version                  BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT chk_payment_method CHECK (method IN ('RAZORPAY', 'CASH', 'CARD_TERMINAL')),
    CONSTRAINT chk_payment_provider CHECK (provider IN ('RAZORPAY', 'MOCK', 'MANUAL')),
    CONSTRAINT chk_payment_status CHECK (status IN (
        'INITIATED', 'PENDING', 'SUCCESSFUL', 'FAILED', 'EXPIRED', 'CONFLICT_RECONCILIATION_REQUIRED'
    )),
    CONSTRAINT chk_payment_amount_positive CHECK (amount > 0)
);

CREATE UNIQUE INDEX uq_payment_gateway_order
    ON payment_attempts (gateway_order_id)
    WHERE gateway_order_id IS NOT NULL;

CREATE UNIQUE INDEX uq_payment_gateway_id
    ON payment_attempts (gateway_payment_id)
    WHERE gateway_payment_id IS NOT NULL;

CREATE INDEX idx_payment_attempts_bill ON payment_attempts (bill_id, created_at DESC);

CREATE TABLE webhook_events (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    provider          VARCHAR(20)  NOT NULL,
    provider_event_id VARCHAR(100) NOT NULL,
    event_type        VARCHAR(60)  NOT NULL,
    signature_valid   BOOLEAN      NOT NULL,
    payload_hash      VARCHAR(64)  NOT NULL,
    processing_status VARCHAR(30)  NOT NULL,
    received_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_webhook_provider_event UNIQUE (provider, provider_event_id),
    CONSTRAINT chk_webhook_processing_status CHECK (processing_status IN (
        'PROCESSED', 'IGNORED_DUPLICATE', 'REJECTED_INVALID_SIG', 'CONFLICT_RECONCILIATION', 'FAILED_VALIDATION'
    ))
);

CREATE TABLE refunds (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    payment_attempt_id BIGINT         NOT NULL REFERENCES payment_attempts (id) ON DELETE RESTRICT,
    bill_id            BIGINT         NOT NULL REFERENCES bills (id) ON DELETE RESTRICT,
    amount             NUMERIC(12, 2) NOT NULL,
    reason             TEXT           NOT NULL,
    gateway_refund_id  VARCHAR(80),
    status             VARCHAR(20)    NOT NULL,
    created_by         BIGINT         NOT NULL,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_refund_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_refund_status CHECK (status IN ('INITIATED', 'PROCESSED', 'FAILED'))
);

CREATE INDEX idx_refunds_bill ON refunds (bill_id, created_at DESC);

