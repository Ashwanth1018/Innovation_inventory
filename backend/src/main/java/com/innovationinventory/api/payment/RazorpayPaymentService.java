package com.innovationinventory.api.payment;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.RazorpayOrderResponse;
import com.innovationinventory.api.dto.OrderReceiptResponse;
import com.innovationinventory.api.dto.VerifyRazorpayPaymentRequest;
import com.innovationinventory.api.order.OrderService;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class RazorpayPaymentService {

    private final RazorpayProperties properties;
    private final RazorpayApiClient razorpayApiClient;
    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    public RazorpayPaymentService(
            RazorpayProperties properties,
            RazorpayApiClient razorpayApiClient,
            OrderService orderService,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.razorpayApiClient = razorpayApiClient;
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    public RazorpayOrderResponse createPaymentOrder(CreateOrderRequest request) {
        requireConfigured();
        OrderService.CheckoutQuote quote = orderService.quoteOrder(request);
        long amountInSubunits = quote.grandTotal()
                .movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();

        String fingerprint = checkoutFingerprint(request);
        RazorpayApiClient.RazorpayOrder razorpayOrder = razorpayApiClient.createOrder(
                amountInSubunits,
                quote.currency(),
                fingerprint);
        if (razorpayOrder.amount() != amountInSubunits || !quote.currency().equals(razorpayOrder.currency())) {
            throw new RazorpayGatewayException("Razorpay returned an order with unexpected payment details");
        }

        return new RazorpayOrderResponse(
                razorpayOrder.id(),
                amountInSubunits,
                quote.currency(),
                properties.keyId(),
                "Innovation Inventory",
                request.customerName(),
                request.customerEmail());
    }

    public OrderReceiptResponse verifyPayment(VerifyRazorpayPaymentRequest request) {
        requireConfigured();
        if (!RazorpaySignatureVerifier.isValid(
                request.razorpayOrderId(),
                request.razorpayPaymentId(),
                request.razorpaySignature(),
                properties.keySecret())) {
            throw new PaymentSignatureException();
        }

        CreateOrderRequest checkoutRequest = request.toCreateOrderRequest();
        OrderService.CheckoutQuote quote = orderService.quoteOrder(checkoutRequest);
        long expectedAmount = quote.grandTotal()
                .movePointRight(2)
                .setScale(0, RoundingMode.UNNECESSARY)
                .longValueExact();
        RazorpayApiClient.RazorpayOrder remoteOrder = razorpayApiClient.fetchOrder(request.razorpayOrderId());
        if (remoteOrder.amount() != expectedAmount
                || !quote.currency().equals(remoteOrder.currency())
                || !checkoutFingerprint(checkoutRequest).equals(remoteOrder.checkoutFingerprint())) {
            throw new PaymentSignatureException();
        }

        return orderService.createOrder(
                checkoutRequest,
                request.razorpayOrderId(),
                request.razorpayPaymentId());
    }

    private void requireConfigured() {
        if (!properties.isConfigured()) {
            throw new RazorpayNotConfiguredException();
        }
    }

    private String checkoutFingerprint(CreateOrderRequest request) {
        try {
            byte[] serialized = objectMapper.writeValueAsBytes(request);
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(serialized);
            return HexFormat.of().formatHex(digest);
        } catch (JacksonException | NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Could not create checkout verification data", exception);
        }
    }
}
