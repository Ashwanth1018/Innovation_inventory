package com.innovationinventory.api.payment;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

public final class RazorpaySignatureVerifier {

    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private RazorpaySignatureVerifier() {
    }

    public static boolean isValid(
            String orderId,
            String paymentId,
            String signature,
            String keySecret) {
        if (orderId == null || paymentId == null || signature == null || keySecret == null) {
            return false;
        }

        byte[] providedSignature;
        try {
            providedSignature = HexFormat.of().parseHex(signature);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        if (providedSignature.length != 32) {
            return false;
        }

        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] expectedSignature = mac.doFinal(
                    (orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expectedSignature, providedSignature);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
    }
}
