ALTER TABLE orders
    ADD COLUMN buyer_gstin VARCHAR(15) NULL,
    ADD COLUMN tax_split_type VARCHAR(12) NULL,
    ADD COLUMN cgst_cents BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN sgst_cents BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN igst_cents BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN fulfillment_status VARCHAR(20) NOT NULL DEFAULT 'PACKED',
    ADD COLUMN status_updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD CONSTRAINT chk_orders_tax_split
        CHECK (tax_split_type IS NULL OR tax_split_type IN ('CGST_SGST', 'IGST')),
    ADD CONSTRAINT chk_orders_fulfillment_status
        CHECK (fulfillment_status IN ('PACKED', 'SHIPPED', 'DELIVERED'));

ALTER TABLE order_items
    ADD COLUMN unit_discount_snapshot DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN line_discount_snapshot DECIMAL(10, 2) NOT NULL DEFAULT 0.00;
