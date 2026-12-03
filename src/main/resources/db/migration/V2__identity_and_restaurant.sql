-- RestoOS Flyway V2 Migration: Staff Identity & Restaurant Profile
-- Owner: Trith (EXEC-02 / T-02.1)
-- Purpose: Individual authenticated staff accounts (FR-024) and single-restaurant configuration (FR-001, FR-031).

CREATE TABLE staff_users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id     UUID         NOT NULL UNIQUE,
    username      VARCHAR(60)  NOT NULL UNIQUE,
    full_name     VARCHAR(120) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(30)  NOT NULL,
    is_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_staff_user_role CHECK (role IN ('OWNER', 'MANAGER', 'KITCHEN_STAFF', 'WAITER', 'CASHIER'))
);

CREATE INDEX idx_staff_users_role_active ON staff_users (role, is_active);

CREATE TABLE restaurant_profiles (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    singleton_key       SMALLINT      NOT NULL DEFAULT 1 UNIQUE,
    name                VARCHAR(120)  NOT NULL,
    tagline             VARCHAR(180),
    address             VARCHAR(255),
    phone               VARCHAR(32),
    gst_number          VARCHAR(32),
    currency            VARCHAR(3)    NOT NULL DEFAULT 'INR',
    timezone            VARCHAR(64)   NOT NULL DEFAULT 'Asia/Kolkata',
    tax_inclusive       BOOLEAN       NOT NULL DEFAULT FALSE,
    tax_config_json     JSONB         NOT NULL DEFAULT '{"cgstRate": 2.50, "sgstRate": 2.50}'::jsonb,
    service_charge_rate NUMERIC(5, 2) NOT NULL DEFAULT 0.00,
    rounding_mode       VARCHAR(20)   NOT NULL DEFAULT 'HALF_UP',
    updated_at          TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_restaurant_singleton CHECK (singleton_key = 1),
    CONSTRAINT chk_service_charge_non_negative CHECK (service_charge_rate >= 0),
    CONSTRAINT chk_rounding_mode CHECK (rounding_mode IN ('HALF_UP', 'HALF_EVEN', 'UP', 'DOWN'))
);

