CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE tb_products (
    id              UUID            NOT NULL DEFAULT gen_random_uuid(),
    name            VARCHAR(255)    NOT NULL,
    description     TEXT,
    sku             VARCHAR(100)    NOT NULL,
    quantity        INTEGER         NOT NULL DEFAULT 0,
    min_quantity    INTEGER         NOT NULL DEFAULT 0,
    unit_price      NUMERIC(10, 2)  NOT NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT uq_products_sku UNIQUE (sku),
    CONSTRAINT chk_products_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_products_min_quantity CHECK (min_quantity >= 0)
);

CREATE TABLE tb_stock_movements (
    id              UUID            NOT NULL DEFAULT gen_random_uuid(),
    product_id      UUID            NOT NULL,
    movement_type   VARCHAR(20)     NOT NULL,
    quantity        INTEGER         NOT NULL,
    reason          VARCHAR(255),
    created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),

    CONSTRAINT pk_stock_movements PRIMARY KEY (id),
    CONSTRAINT fk_stock_movements_product
                                FOREIGN KEY (product_id)
                                REFERENCES tb_products(id)
                                ON DELETE RESTRICT
);

CREATE INDEX idx_stock_movements_product_id
    ON tb_stock_movements(product_id);

CREATE INDEX idx_stock_movements_created_at
    ON tb_stock_movements(created_at);