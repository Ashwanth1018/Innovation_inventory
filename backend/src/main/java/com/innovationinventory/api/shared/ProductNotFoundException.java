package com.innovationinventory.api.shared;

public class ProductNotFoundException extends ResourceNotFoundException {

    public ProductNotFoundException(String sku) {
        super("Product with SKU '" + sku + "' was not found");
    }
}
