package com.innovationinventory.api.payment;

import com.innovationinventory.api.order.OrderService;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class RazorpayPaymentServiceTest {

    @Test
    void rejectsPaymentOrderCreationWhenCredentialsAreMissing() {
        RazorpayApiClient apiClient = mock(RazorpayApiClient.class);
        OrderService orderService = mock(OrderService.class);
        ObjectMapper objectMapper = mock(ObjectMapper.class);
        RazorpayPaymentService paymentService = new RazorpayPaymentService(
                new RazorpayProperties("", ""),
                apiClient,
                orderService,
                objectMapper);

        RazorpayNotConfiguredException exception = assertThrows(
                RazorpayNotConfiguredException.class,
                () -> paymentService.createPaymentOrder(null));

        assertTrue(exception.getMessage().contains("RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET"));
        verifyNoInteractions(apiClient, orderService, objectMapper);
    }
}
