-- RestoOS Flyway V10 Migration: Phase 3 ERP Inventory, Units, Stock Movements, Reservations & Versioned Recipes
-- Owner: Ansh (EXEC-06 / T-06.1)

CREATE TABLE units_of_measure (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(20)  NOT NULL UNIQUE,
    name        VARCHAR(80)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO units_of_measure (code, name) VALUES
    ('KG', 'Kilogram'),
    ('G', 'Gram'),
    ('L', 'Litre'),
    ('ML', 'Millilitre'),
    ('PCS', 'Pieces')
ON CONFLICT (code) DO NOTHING;

CREATE TABLE inventory_items (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    public_id      UUID           NOT NULL UNIQUE,
    sku            VARCHAR(40)    NOT NULL UNIQUE,
    name           VARCHAR(160)   NOT NULL,
    unit_id        BIGINT         NOT NULL REFERENCES units_of_measure (id) ON DELETE RESTRICT,
    current_qty    NUMERIC(12, 3) NOT NULL DEFAULT 0,
    reserved_qty   NUMERIC(12, 3) NOT NULL DEFAULT 0,
    reorder_level  NUMERIC(12, 3) NOT NULL DEFAULT 0,
    unit_cost      NUMERIC(12, 2) NOT NULL DEFAULT 0,
    active         BOOLEAN        NOT NULL DEFAULT TRUE,
    version        BIGINT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_inv_qty_non_negative CHECK (
        current_qty >= 0 AND reserved_qty >= 0 AND reorder_level >= 0 AND unit_cost >= 0
    )
);

CREATE INDEX idx_inventory_items_low_stock ON inventory_items (active, current_qty, reorder_level);

CREATE TABLE stock_movements (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    inventory_item_id  BIGINT         NOT NULL REFERENCES inventory_items (id) ON DELETE RESTRICT,
    movement_type      VARCHAR(32)    NOT NULL,
    quantity_delta     NUMERIC(12, 3) NOT NULL,
    reference_type     VARCHAR(40),
    reference_id       BIGINT,
    note               VARCHAR(255),
    actor_staff_id     BIGINT,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_stock_movement_type CHECK (
        movement_type IN ('RECEIPT', 'RESERVE', 'CONSUME', 'RELEASE', 'WASTAGE', 'ADJUSTMENT')
    )
);

CREATE INDEX idx_stock_movements_item_created ON stock_movements (inventory_item_id, created_at DESC);

CREATE TABLE stock_reservations (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    inventory_item_id  BIGINT         NOT NULL REFERENCES inventory_items (id) ON DELETE RESTRICT,
    order_id           BIGINT         NOT NULL REFERENCES orders (id) ON DELETE RESTRICT,
    order_item_id      BIGINT         REFERENCES order_items (id) ON DELETE RESTRICT,
    quantity           NUMERIC(12, 3) NOT NULL,
    status             VARCHAR(24)    NOT NULL,
    version            BIGINT         NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_stock_res_qty_positive CHECK (quantity > 0),
    CONSTRAINT chk_stock_res_status CHECK (status IN ('RESERVED', 'CONSUMED', 'RELEASED'))
);

CREATE INDEX idx_stock_reservations_order ON stock_reservations (order_id, status);

CREATE TABLE recipes (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    menu_item_id       BIGINT       NOT NULL UNIQUE REFERENCES menu_items (id) ON DELETE RESTRICT,
    name               VARCHAR(160) NOT NULL,
    active_version_id  BIGINT,
    version            BIGINT       NOT NULL DEFAULT 0,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE recipe_versions (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipe_id       BIGINT         NOT NULL REFERENCES recipes (id) ON DELETE RESTRICT,
    version_number  INTEGER        NOT NULL,
    yield_servings  NUMERIC(10, 2) NOT NULL DEFAULT 1,
    notes           VARCHAR(500),
    created_by      BIGINT,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_recipe_version_num UNIQUE (recipe_id, version_number),
    CONSTRAINT chk_recipe_yield_positive CHECK (yield_servings > 0)
);

CREATE TABLE recipe_ingredients (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    recipe_version_id     BIGINT         NOT NULL REFERENCES recipe_versions (id) ON DELETE RESTRICT,
    inventory_item_id     BIGINT         NOT NULL REFERENCES inventory_items (id) ON DELETE RESTRICT,
    quantity_per_serving  NUMERIC(12, 3) NOT NULL,
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_recipe_ver_item UNIQUE (recipe_version_id, inventory_item_id),
    CONSTRAINT chk_recipe_ing_qty_positive CHECK (quantity_per_serving > 0)
);

