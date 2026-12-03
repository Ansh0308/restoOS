-- RestoOS Flyway V3 Migration: Dining Areas, Tables, Permanent QRs & Menu Catalog
-- Owner: Bhavin (EXEC-02 / T-02.2)
-- Purpose: Tables & revocable ZXing QR identities (FR-002) and Menu/Modifiers (FR-004, FR-023).

CREATE TABLE dining_areas (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(80) NOT NULL UNIQUE,
    display_order INTEGER     NOT NULL DEFAULT 0,
    is_active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_dining_areas_active ON dining_areas (is_active, display_order);

CREATE TABLE dining_tables (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID        NOT NULL UNIQUE,
    dining_area_id BIGINT      REFERENCES dining_areas (id) ON DELETE RESTRICT,
    table_code     VARCHAR(20) NOT NULL UNIQUE,
    capacity       INTEGER     NOT NULL,
    is_active      BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_dining_table_capacity CHECK (capacity > 0)
);

CREATE INDEX idx_dining_tables_active ON dining_tables (is_active, table_code);

CREATE TABLE table_qr_identities (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    dining_table_id     BIGINT       NOT NULL REFERENCES dining_tables (id) ON DELETE RESTRICT,
    token_hash          VARCHAR(64)  NOT NULL UNIQUE,
    qr_token            VARCHAR(128),
    is_active           BOOLEAN      NOT NULL DEFAULT TRUE,
    revoked_at          TIMESTAMPTZ,
    revoked_by_staff_id BIGINT,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Critical invariant (FR-002): At most one active permanent QR identity per table
CREATE UNIQUE INDEX uq_table_one_active_qr
    ON table_qr_identities (dining_table_id)
    WHERE is_active = TRUE;

CREATE TABLE menu_categories (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name          VARCHAR(80) NOT NULL UNIQUE,
    display_order INTEGER     NOT NULL DEFAULT 0,
    is_active     BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_menu_cat_order ON menu_categories (is_active, display_order);

CREATE TABLE menu_items (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id     UUID           NOT NULL UNIQUE,
    category_id   BIGINT         NOT NULL REFERENCES menu_categories (id) ON DELETE RESTRICT,
    name          VARCHAR(120)   NOT NULL,
    description   TEXT,
    base_price    NUMERIC(12, 2) NOT NULL,
    dietary_tag   VARCHAR(30)    NOT NULL DEFAULT 'VEG',
    allergen_info VARCHAR(255),
    image_path    VARCHAR(255),
    is_available  BOOLEAN        NOT NULL DEFAULT TRUE,
    is_active     BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_menu_item_price_non_negative CHECK (base_price >= 0),
    CONSTRAINT chk_menu_item_dietary_tag CHECK (dietary_tag IN ('VEG', 'NON_VEG', 'VEGAN', 'EGG'))
);

CREATE INDEX idx_menu_items_cat_avail ON menu_items (category_id, is_active, is_available);

CREATE TABLE modifier_groups (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    menu_item_id BIGINT      NOT NULL REFERENCES menu_items (id) ON DELETE RESTRICT,
    name         VARCHAR(80) NOT NULL,
    is_required  BOOLEAN     NOT NULL DEFAULT FALSE,
    max_select   INTEGER     NOT NULL DEFAULT 1,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_modifier_group_max_select CHECK (max_select > 0)
);

CREATE TABLE modifier_options (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    modifier_group_id BIGINT         NOT NULL REFERENCES modifier_groups (id) ON DELETE RESTRICT,
    name              VARCHAR(80)    NOT NULL,
    price_delta       NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    is_available      BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW()
);
