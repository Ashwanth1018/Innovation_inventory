-- 1. Stock movement audit log (every DEDUCT and RESTORE per order & SKU)
CREATE TABLE stock_audit_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    order_code VARCHAR(40) NOT NULL,
    sku VARCHAR(64) NOT NULL,
    action VARCHAR(16) NOT NULL,
    quantity_delta INT NOT NULL,
    stock_before INT NOT NULL,
    stock_after INT NOT NULL,
    note VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_stock_audit_order_code (order_code),
    INDEX idx_stock_audit_sku (sku),
    CONSTRAINT chk_stock_audit_action CHECK (action IN ('DEDUCT', 'RESTORE'))
);

-- 2. Index on orders to quickly check daily COD orders & 24h cancellation strikes per email
CREATE INDEX idx_orders_email_created ON orders (customer_email, created_at);
CREATE INDEX idx_orders_email_cancelled ON orders (customer_email, cancelled_at);