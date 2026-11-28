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
        BigDecimal discountAmount,
        String buyerGstin,
        String taxSplitType,
        long cgstCents,
        long sgstCents,
        long igstCents,
        String status,
        String fulfillmentStatus,
        LocalDateTime statusUpdatedAt,
        LocalDateTime createdAt,
        boolean canCancel,
        String statusNote,
        LocalDateTime cancelledAt,
        String cancellationNote,
        String refundStatus,
        String refundMessage,
        List<OrderItemSummary> items) {
}
