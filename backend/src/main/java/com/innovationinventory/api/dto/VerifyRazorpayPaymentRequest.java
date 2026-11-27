package com.innovationinventory.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record VerifyRazorpayPaymentRequest(
        @NotBlank String razorpayOrderId,
        @NotBlank String razorpayPaymentId,
        @NotBlank String razorpaySignature,
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        @NotBlank String shippingAddress,
        @NotBlank String paymentMethod,
        @NotBlank String currency,
        @NotEmpty List<@Valid OrderItemRequest> items) {

    public CreateOrderRequest toCreateOrderRequest() {
        return new CreateOrderRequest(
                customerName,
                customerEmail,
                shippingAddress,
                paymentMethod,
                currency,
                items);
    }
}
