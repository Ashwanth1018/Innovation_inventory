package com.innovationinventory.api.payment;

public class PaymentSignatureException extends RuntimeException {

    public PaymentSignatureException() {
        super("Razorpay payment signature could not be verified.");
    }
}
