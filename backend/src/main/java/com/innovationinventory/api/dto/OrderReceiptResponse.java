package com.innovationinventory.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderReceiptResponse(
        String orderCode,
        String customerName,
        String customerEmail,
        String shippingAddress,
        String paymentMethod,
        String currency,
        BigDecimal subtotal,
        BigDecimal gstAmount,
        BigDecimal shippingFee,
        BigDecimal grandTotal,
        String status,
        LocalDateTime createdAt,
        List<OrderItemSummary> items) {
}
