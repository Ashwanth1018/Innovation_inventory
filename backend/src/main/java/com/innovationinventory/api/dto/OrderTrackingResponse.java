package com.innovationinventory.api.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderTrackingResponse(
        String orderCode,
        String fulfillmentStatus,
        LocalDateTime statusUpdatedAt,
        String statusNote,
        String currency,
        BigDecimal grandTotal,
        boolean canCancel,
        LocalDateTime cancelledAt,
        String cancellationNote,
        String refundStatus,
        String refundMessage,
        List<OrderItemSummary> items) {
}
