package com.innovationinventory.api.dto;

public record RazorpayOrderResponse(
        String razorpayOrderId,
        long amountInSubunits,
        String currency,
        String keyId,
        String merchantName,
        String customerName,
        String customerEmail) {
}
