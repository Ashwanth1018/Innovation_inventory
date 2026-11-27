package com.innovationinventory.api.payment;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "razorpay")
public record RazorpayProperties(String keyId, String keySecret) {

    public boolean isConfigured() {
        return keyId != null
                && !keyId.isBlank()
                && !"rzp_test_replace_me".equals(keyId)
                && keySecret != null
                && !keySecret.isBlank()
                && !"replace_with_secret".equals(keySecret);
    }
}
