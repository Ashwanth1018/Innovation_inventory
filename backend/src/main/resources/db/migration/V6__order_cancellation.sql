ALTER TABLE orders
    ADD COLUMN cancelled_at TIMESTAMP NULL,
    ADD COLUMN cancellation_note VARCHAR(255) NULL,
    ADD COLUMN refund_status VARCHAR(24) NOT NULL DEFAULT 'NOT_APPLICABLE';

ALTER TABLE orders
    DROP CHECK chk_orders_fulfillment_status,
    ADD CONSTRAINT chk_orders_fulfillment_status
        CHECK (fulfillment_status IN ('CREATED', 'CONFIRMED', 'PACKED', 'SHIPPED', 'DELIVERED', 'CANCELLED'));
