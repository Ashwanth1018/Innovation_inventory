package com.innovationinventory.api.payment;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RazorpaySignatureVerifierTest {

    private static final String VALID_SIGNATURE =
            "b272703480fdac0ab4f26fe91c1959f257538587c322654319fc83e455f8a95d";

    @Test
    void acceptsValidHmacSha256Signature() {
        assertTrue(RazorpaySignatureVerifier.isValid(
                "order_test_123",
                "pay_test_456",
                VALID_SIGNATURE,
                "test_secret"));
    }

    @Test
    void rejectsTamperedSignature() {
        assertFalse(RazorpaySignatureVerifier.isValid(
                "order_test_123",
                "pay_test_456",
                "a272703480fdac0ab4f26fe91c1959f257538587c322654319fc83e455f8a95d",
                "test_secret"));
    }

    @Test
    void rejectsMalformedSignaturesAndMissingInputs() {
        assertFalse(RazorpaySignatureVerifier.isValid(
                "order_test_123",
                "pay_test_456",
                "not-hex",
                "test_secret"));
        assertFalse(RazorpaySignatureVerifier.isValid(
                "order_test_123",
                "pay_test_456",
                "aabb",
                "test_secret"));
        assertFalse(RazorpaySignatureVerifier.isValid(
                null,
                "pay_test_456",
                VALID_SIGNATURE,
                "test_secret"));
    }
}
