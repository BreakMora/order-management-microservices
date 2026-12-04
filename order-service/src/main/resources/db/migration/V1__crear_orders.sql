CREATE TABLE orders (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT         NOT NULL, -- referencia lógica a User Service (sin FK entre bases)
    status     VARCHAR(20)    NOT NULL,
    total      NUMERIC(14, 2) NOT NULL,
    created_at TIMESTAMP      NOT NULL DEFAULT now(),
    updated_at TIMESTAMP      NOT NULL DEFAULT now()
);

CREATE TABLE order_items (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT         NOT NULL REFERENCES orders (id),
    product_id BIGINT         NOT NULL, -- referencia lógica a Product Service
    quantity   INT            NOT NULL CHECK (quantity >= 1),
    unit_price NUMERIC(12, 2) NOT NULL
);

CREATE INDEX idx_orders_user ON orders (user_id);
CREATE INDEX idx_order_items_order ON order_items (order_id);
