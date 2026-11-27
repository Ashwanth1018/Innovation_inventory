package com.innovationinventory.api.shared;

import com.innovationinventory.api.order.InsufficientStockException;
import com.innovationinventory.api.payment.PaymentSignatureException;
import com.innovationinventory.api.payment.RazorpayNotConfiguredException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void mapsRazorpayConfigurationAndSignatureErrorsToHttpStatus() {
        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                handler.handleRazorpayNotConfigured(new RazorpayNotConfiguredException()).getStatusCode());
        assertEquals(
                HttpStatus.UNAUTHORIZED,
                handler.handlePaymentSignature(new PaymentSignatureException()).getStatusCode());
    }

    @Test
    void mapsInsufficientStockToConflict() {
        assertEquals(
                HttpStatus.CONFLICT,
                handler.handleInsufficientStock(new InsufficientStockException("SKU-01")).getStatusCode());
    }
}
