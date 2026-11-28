package com.innovationinventory.api.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "razorpay")
public record RazorpayProperties(String keyId, String keySecret) {

    public boolean isConfigured() {
        return keyId != null
                && !keyId.isBlank()
                && keySecret != null
                && !keySecret.isBlank();
    }
}
