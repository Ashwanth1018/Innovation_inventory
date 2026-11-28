package com.innovationinventory.api.dto;

import java.math.BigDecimal;

public record OrderItemSummary(
        String sku,
        String name,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal unitDiscount,
        BigDecimal discountAmount,
        int bulkDiscountPercent,
        BigDecimal lineTotal) {
}
