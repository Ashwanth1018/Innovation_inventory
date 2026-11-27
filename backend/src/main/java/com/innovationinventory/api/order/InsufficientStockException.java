package com.innovationinventory.api.order;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(String sku) {
        super("Insufficient stock for SKU: " + sku);
    }
}
