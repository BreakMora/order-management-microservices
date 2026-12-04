CREATE TABLE notifications (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT       NOT NULL, -- referencia lógica a User Service
    order_id     BIGINT       NOT NULL, -- referencia lógica a Order Service
    event        VARCHAR(40)  NOT NULL,
    order_status VARCHAR(20)  NOT NULL,
    recipient    VARCHAR(160),
    subject      VARCHAR(200),
    status       VARCHAR(10)  NOT NULL CHECK (status IN ('SENT', 'FAILED')),
    error        VARCHAR(500),
    created_at   TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX idx_notifications_order ON notifications (order_id);
