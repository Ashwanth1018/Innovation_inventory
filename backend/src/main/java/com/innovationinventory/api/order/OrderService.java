package com.innovationinventory.api.order;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.OrderItemRequest;
import com.innovationinventory.api.dto.OrderItemSummary;
import com.innovationinventory.api.dto.OrderReceiptResponse;
import com.innovationinventory.api.product.Product;
import com.innovationinventory.api.product.ProductRepository;
import com.innovationinventory.api.shared.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final BigDecimal GST_RATE = new BigDecimal("0.18");
    private static final BigDecimal INR_FREE_SHIPPING_THRESHOLD = new BigDecimal("5000.00");
    private static final BigDecimal USD_FREE_SHIPPING_THRESHOLD = new BigDecimal("60.00");
    private static final BigDecimal INR_SHIPPING_FEE = new BigDecimal("199.00");
    private static final BigDecimal USD_SHIPPING_FEE = new BigDecimal("12.00");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final EntityManager entityManager;

    public OrderService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            EntityManager entityManager) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.entityManager = entityManager;
    }

    @Transactional
    public OrderReceiptResponse createOrder(CreateOrderRequest request) {
        return persistOrder(request, "CONFIRMED", null, null);
    }

    @Transactional
    public OrderReceiptResponse createOrder(
            CreateOrderRequest request,
            String razorpayOrderId,
            String razorpayPaymentId) {
        Order existingOrder = orderRepository.findByRazorpayPaymentId(razorpayPaymentId).orElse(null);
        if (existingOrder == null) {
            existingOrder = orderRepository.findByRazorpayOrderId(razorpayOrderId).orElse(null);
        }
        if (existingOrder != null) {
            return toReceipt(existingOrder);
        }
        return persistOrder(request, "PAID", razorpayOrderId, razorpayPaymentId);
    }

    @Transactional(readOnly = true)
    public CheckoutQuote quoteOrder(CreateOrderRequest request) {
        String currency = validateCurrency(request.currency());
        BigDecimal subtotal = ZERO;
        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findBySku(itemRequest.sku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with SKU '" + itemRequest.sku() + "' was not found"));
            if (product.getStockQty() < itemRequest.quantity()) {
                throw new InsufficientStockException(itemRequest.sku());
            }
            BigDecimal unitPrice = unitPrice(product, currency);
            subtotal = subtotal.add(unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity())))
                    .setScale(2, RoundingMode.HALF_UP);
        }
        return calculateTotals(subtotal, currency);
    }

    private OrderReceiptResponse persistOrder(
            CreateOrderRequest request,
            String status,
            String razorpayOrderId,
            String razorpayPaymentId) {
        String currency = validateCurrency(request.currency());

        BigDecimal subtotal = ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findBySku(itemRequest.sku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with SKU '" + itemRequest.sku() + "' was not found"));

            if (productRepository.decrementStock(product.getId(), itemRequest.quantity()) == 0) {
                throw new InsufficientStockException(itemRequest.sku());
            }

            BigDecimal unitPrice = unitPrice(product, currency);
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(itemRequest.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal).setScale(2, RoundingMode.HALF_UP);
            orderItems.add(new OrderItem(product, itemRequest.quantity(), unitPrice));
        }

        CheckoutQuote totals = calculateTotals(subtotal, currency);

        Order order = new Order(
                generateOrderCode(),
                request.customerName(),
                request.customerEmail(),
                request.shippingAddress(),
                request.paymentMethod(),
                currency,
                subtotal,
                totals.gstAmount(),
                totals.shippingFee(),
                totals.grandTotal(),
                status);
        order.setRazorpayPayment(razorpayOrderId, razorpayPaymentId);
        orderItems.forEach(order::addItem);

        Order savedOrder = orderRepository.saveAndFlush(order);
        entityManager.refresh(savedOrder);
        return toReceipt(savedOrder);
    }

    private String validateCurrency(String currency) {
        if (!"INR".equals(currency) && !"USD".equals(currency)) {
            throw new IllegalArgumentException("Currency must be INR or USD");
        }
        return currency;
    }

    private BigDecimal unitPrice(Product product, String currency) {
        return ("INR".equals(currency) ? product.getPriceInr() : product.getPriceUsd())
                .setScale(2, RoundingMode.HALF_UP);
    }

    private CheckoutQuote calculateTotals(BigDecimal subtotal, String currency) {
        BigDecimal normalizedSubtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal gstAmount = normalizedSubtotal.multiply(GST_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal shippingThreshold = "INR".equals(currency)
                ? INR_FREE_SHIPPING_THRESHOLD
                : USD_FREE_SHIPPING_THRESHOLD;
        BigDecimal shippingFee = normalizedSubtotal.compareTo(shippingThreshold) >= 0
                ? ZERO
                : ("INR".equals(currency) ? INR_SHIPPING_FEE : USD_SHIPPING_FEE);
        BigDecimal grandTotal = normalizedSubtotal.add(gstAmount).add(shippingFee)
                .setScale(2, RoundingMode.HALF_UP);
        return new CheckoutQuote(normalizedSubtotal, gstAmount, shippingFee, grandTotal, currency);
    }

    public record CheckoutQuote(
            BigDecimal subtotal,
            BigDecimal gstAmount,
            BigDecimal shippingFee,
            BigDecimal grandTotal,
            String currency) {
    }

    @Transactional(readOnly = true)
    public OrderReceiptResponse getOrderByCode(String orderCode) {
        Order order = orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Order '" + orderCode + "' was not found"));
        return toReceipt(order);
    }

    private String generateOrderCode() {
        for (int attempt = 0; attempt < 10_000; attempt++) {
            String orderCode = "INV-2026-" + String.format(
                    Locale.ROOT,
                    "%04d",
                    ThreadLocalRandom.current().nextInt(10_000));
            if (!orderRepository.existsByOrderCode(orderCode)) {
                return orderCode;
            }
        }
        throw new IllegalStateException("Unable to generate a unique order code");
    }

    private OrderReceiptResponse toReceipt(Order order) {
        var items = order.getItems().stream()
                .map(item -> {
                    BigDecimal unitPrice = item.getUnitPriceSnapshot().setScale(2, RoundingMode.HALF_UP);
                    BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    return new OrderItemSummary(
                            item.getProduct().getSku(),
                            item.getProduct().getName(),
                            item.getQuantity(),
                            unitPrice,
                            lineTotal);
                })
                .toList();

        return new OrderReceiptResponse(
                order.getOrderCode(),
                order.getCustomerName(),
                order.getCustomerEmail(),
                order.getShippingAddress(),
                order.getPaymentMethod(),
                order.getCurrency(),
                order.getSubtotal().setScale(2, RoundingMode.HALF_UP),
                order.getGstAmount().setScale(2, RoundingMode.HALF_UP),
                order.getShippingFee().setScale(2, RoundingMode.HALF_UP),
                order.getGrandTotal().setScale(2, RoundingMode.HALF_UP),
                order.getStatus(),
                order.getCreatedAt(),
                items);
    }
}
