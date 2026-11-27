package com.innovationinventory.api.payment;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.OrderReceiptResponse;
import com.innovationinventory.api.dto.RazorpayOrderResponse;
import com.innovationinventory.api.dto.VerifyRazorpayPaymentRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/razorpay")
public class RazorpayPaymentController {

    private final RazorpayPaymentService paymentService;

    public RazorpayPaymentController(RazorpayPaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/order")
    public RazorpayOrderResponse createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return paymentService.createPaymentOrder(request);
    }

    @PostMapping("/verify")
    public ResponseEntity<OrderReceiptResponse> verifyPayment(
            @Valid @RequestBody VerifyRazorpayPaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paymentService.verifyPayment(request));
    }
}
