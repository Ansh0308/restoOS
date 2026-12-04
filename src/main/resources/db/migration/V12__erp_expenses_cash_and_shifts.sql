-- RestoOS Flyway V12 Migration: ERP Expenses, Cash Drawer Reconciliation & Staff Shifts
-- Owner: Trith (EXEC-06 / T-06.3)
-- Purpose: Operating expenses, cash register open/close variance tracking, and staff shift attendance/handovers (FR-036, FR-039, SUP-INV-001).

CREATE TABLE cash_sessions (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id            UUID           NOT NULL UNIQUE,
    session_code         VARCHAR(32)    NOT NULL UNIQUE,
    register_name        VARCHAR(60)    NOT NULL DEFAULT 'MAIN_COUNTER',
    status               VARCHAR(16)    NOT NULL,
    opened_by_staff_id   BIGINT         NOT NULL REFERENCES staff_users (id) ON DELETE RESTRICT,
    opened_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    opening_float        NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    expected_cash_sales  NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    cash_expenses_paid   NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    expected_closing_cash NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    actual_closing_cash  NUMERIC(12, 2),
    variance_amount      NUMERIC(12, 2),
    closed_by_staff_id   BIGINT         REFERENCES staff_users (id) ON DELETE RESTRICT,
    closed_at            TIMESTAMPTZ,
    closing_notes        TEXT,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    version              BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT chk_cash_session_status CHECK (status IN ('OPEN', 'CLOSED')),
    CONSTRAINT chk_cash_session_opening_non_neg CHECK (opening_float >= 0),
    CONSTRAINT chk_cash_session_actual_non_neg CHECK (actual_closing_cash IS NULL OR actual_closing_cash >= 0)
);

CREATE UNIQUE INDEX uq_cash_sessions_open_register
    ON cash_sessions (register_name)
    WHERE status = 'OPEN';

CREATE INDEX idx_cash_sessions_opened_at
    ON cash_sessions (opened_at DESC);

CREATE TABLE expenses (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id             UUID           NOT NULL UNIQUE,
    expense_number        VARCHAR(32)    NOT NULL UNIQUE,
    expense_date          DATE           NOT NULL,
    category              VARCHAR(32)    NOT NULL,
    description           VARCHAR(255)   NOT NULL,
    vendor_name           VARCHAR(120),
    invoice_reference     VARCHAR(80),
    amount                NUMERIC(12, 2) NOT NULL,
    tax_amount            NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    payment_method        VARCHAR(24)    NOT NULL,
    cash_session_id       BIGINT         REFERENCES cash_sessions (id) ON DELETE RESTRICT,
    recorded_by_staff_id  BIGINT         NOT NULL REFERENCES staff_users (id) ON DELETE RESTRICT,
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_expense_category CHECK (category IN (
        'INGREDIENTS', 'UTILITIES', 'RENT', 'SALARIES', 'MAINTENANCE', 'MARKETING', 'PACKAGING', 'MISC'
    )),
    CONSTRAINT chk_expense_payment_method CHECK (payment_method IN (
        'CASH_DRAWER', 'BANK_TRANSFER', 'UPI', 'CARD', 'PETTY_CASH'
    )),
    CONSTRAINT chk_expense_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_expense_tax_non_negative CHECK (tax_amount >= 0),
    CONSTRAINT chk_expense_cash_drawer_session CHECK (
        payment_method <> 'CASH_DRAWER' OR cash_session_id IS NOT NULL
    )
);

CREATE INDEX idx_expenses_date
    ON expenses (expense_date DESC, id DESC);

CREATE INDEX idx_expenses_cash_session
    ON expenses (cash_session_id);

CREATE TABLE staff_shifts (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id             UUID         NOT NULL UNIQUE,
    staff_user_id         BIGINT       NOT NULL REFERENCES staff_users (id) ON DELETE RESTRICT,
    shift_date            DATE         NOT NULL,
    shift_label           VARCHAR(40)  NOT NULL DEFAULT 'GENERAL',
    scheduled_start_time  VARCHAR(16),
    scheduled_end_time    VARCHAR(16),
    clock_in_at           TIMESTAMPTZ,
    clock_out_at          TIMESTAMPTZ,
    status                VARCHAR(24)  NOT NULL,
    handover_to_staff_id  BIGINT       REFERENCES staff_users (id) ON DELETE RESTRICT,
    handover_notes        TEXT,
    cash_session_id       BIGINT       REFERENCES cash_sessions (id) ON DELETE RESTRICT,
    created_by_staff_id   BIGINT       NOT NULL REFERENCES staff_users (id) ON DELETE RESTRICT,
    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    version               BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT chk_staff_shift_status CHECK (status IN (
        'SCHEDULED', 'ACTIVE', 'COMPLETED', 'HANDED_OVER', 'CANCELLED'
    )),
    CONSTRAINT chk_staff_shift_clock_order CHECK (
        clock_out_at IS NULL OR clock_in_at IS NULL OR clock_out_at >= clock_in_at
    )
);

CREATE UNIQUE INDEX uq_staff_shifts_active_staff
    ON staff_shifts (staff_user_id)
    WHERE status = 'ACTIVE';

CREATE INDEX idx_staff_shifts_date
    ON staff_shifts (shift_date DESC, id DESC);
