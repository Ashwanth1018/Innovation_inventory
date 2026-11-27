ALTER TABLE orders
    ADD COLUMN razorpay_order_id VARCHAR(64) NULL,
    ADD COLUMN razorpay_payment_id VARCHAR(64) NULL,
    ADD UNIQUE KEY uq_orders_razorpay_order_id (razorpay_order_id),
    ADD UNIQUE KEY uq_orders_razorpay_payment_id (razorpay_payment_id);
