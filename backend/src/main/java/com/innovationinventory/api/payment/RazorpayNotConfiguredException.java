package com.innovationinventory.api.payment;

public class RazorpayNotConfiguredException extends RuntimeException {

    public RazorpayNotConfiguredException() {
        super("Razorpay is not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
    }
}
