package com.innovationinventory.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record VerifyRazorpayPaymentRequest(
        @NotBlank String razorpayOrderId,
        @NotBlank String razorpayPaymentId,
        @NotBlank String razorpaySignature,
        @NotBlank String customerName,
        @NotBlank @Email String customerEmail,
        @NotBlank String shippingAddress,
        @Pattern(regexp = "^$|\\d{6}") String deliveryPincode,
        @Pattern(regexp = "^$|[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]") String buyerGstin,
        @NotBlank String paymentMethod,
        @NotBlank String currency,
        @NotEmpty List<@Valid OrderItemRequest> items) {

    public CreateOrderRequest toCreateOrderRequest() {
        return new CreateOrderRequest(
                customerName,
                customerEmail,
                shippingAddress,
                deliveryPincode,
                buyerGstin,
                paymentMethod,
                currency,
                items);
    }
}
