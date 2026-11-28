package com.innovationinventory.api.order;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.OrderItemRequest;
import com.innovationinventory.api.dto.OrderItemSummary;
import com.innovationinventory.api.dto.OrderReceiptResponse;
import com.innovationinventory.api.dto.OrderTrackingResponse;
import com.innovationinventory.api.product.Product;
import com.innovationinventory.api.product.ProductRepository;
import com.innovationinventory.api.shipping.PincodeService;
import com.innovationinventory.api.shared.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class OrderService {

    private static final BigDecimal GST_RATE = new BigDecimal("18");
    private static final BigDecimal INR_FREE_SHIPPING_THRESHOLD = new BigDecimal("5000.00");
    private static final BigDecimal USD_FREE_SHIPPING_THRESHOLD = new BigDecimal("60.00");
    private static final BigDecimal INR_SHIPPING_FEE = new BigDecimal("199.00");
    private static final BigDecimal USD_SHIPPING_FEE = new BigDecimal("12.00");
    static final int MAX_CANCELLATIONS_PER_24H = 3;
    static final int COOLDOWN_MINUTES = 30;
    static final int MAX_COD_ORDERS_PER_24H = 2;
    static final long HIGH_VALUE_COD_LIMIT_PAISE = 2_500_000L;
    static final int CANCELLATION_GRACE_MINUTES = 15;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final StockAuditLogRepository stockAuditLogRepository;
    private final EntityManager entityManager;
    private final PincodeService pincodeService;

    public OrderService(
            ProductRepository productRepository,
            OrderRepository orderRepository,
            StockAuditLogRepository stockAuditLogRepository,
            EntityManager entityManager,
            PincodeService pincodeService) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.stockAuditLogRepository = stockAuditLogRepository;
        this.entityManager = entityManager;
        this.pincodeService = pincodeService;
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

    @Transactional
    public OrderReceiptResponse cancelOrder(String orderCode, String reason) {
        Order order = orderRepository.findByOrderCodeForUpdate(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order '" + orderCode + "' was not found"));
        if ("CANCELLED".equals(order.getFulfillmentStatus())) {
            throw new OrderPolicyException("Order has already been cancelled.");
        }
        if ("SHIPPED".equals(order.getFulfillmentStatus())) {
            throw new OrderPolicyException("Order has already shipped and cannot be cancelled.");
        }
        if ("DELIVERED".equals(order.getFulfillmentStatus())) {
            throw new OrderPolicyException("Delivered orders cannot be cancelled.");
        }
        if ("PACKED".equals(order.getFulfillmentStatus())) {
            throw new OrderPolicyException("Order is PACK_LOCKED because packing has started; cancellation is unavailable.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (!order.canBeCancelled(now, CANCELLATION_GRACE_MINUTES)) {
            throw new OrderPolicyException(
                    "The 15-minute cancellation grace window has expired or this order is not yet cancellable.");
        }
        ensureNotInCancellationCooldown(order.getCustomerEmail());

        for (OrderItem item : order.getItems()) {
            Product product = productRepository.findBySkuForUpdate(item.getProduct().getSku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with SKU '" + item.getProduct().getSku() + "' was not found"));
            entityManager.refresh(product);
            int stockBefore = product.getStockQty();
            if (productRepository.incrementStock(product.getId(), item.getQuantity()) != 1) {
                throw new IllegalStateException(
                        "Could not restore stock for SKU '" + product.getSku() + "'.");
            }
            stockAuditLogRepository.save(new StockAuditLog(
                    order.getOrderCode(),
                    product.getSku(),
                    "RESTORE",
                    item.getQuantity(),
                    stockBefore,
                    Math.addExact(stockBefore, item.getQuantity()),
                    "Order cancelled; stock restored."));
        }

        boolean refundPending = "PAID".equalsIgnoreCase(order.getStatus())
                || !"COD".equalsIgnoreCase(order.getPaymentMethod());
        String cancellationNote = reason == null || reason.isBlank()
                ? "Cancelled by customer."
                : reason.trim();
        order.cancel(cancellationNote, refundPending, now);
        return toReceipt(orderRepository.saveAndFlush(order));
    }

    @Transactional(readOnly = true)
    public CheckoutQuote quoteOrder(CreateOrderRequest request) {
        ensureNotInCancellationCooldown(request.customerEmail());
        String currency = validateCurrency(request.currency());
        ensureCodDailyLimit(request);
        long subtotalCents = 0;
        long discountCents = 0;
        for (OrderItemRequest itemRequest : request.items()) {
            Product product = findProduct(itemRequest.sku());
            if (product.getStockQty() < itemRequest.quantity()) {
                throw new InsufficientStockException(itemRequest.sku());
            }
            LinePricing pricing = priceLine(unitPrice(product, currency), itemRequest.quantity());
            subtotalCents = Math.addExact(subtotalCents, pricing.netLineCents());
            discountCents = Math.addExact(discountCents, pricing.lineDiscountCents());
        }
        CheckoutQuote totals = calculateTotals(subtotalCents, discountCents, currency);
        ensureCodValueLimit(request, totals);
        return totals;
    }

    private OrderReceiptResponse persistOrder(
            CreateOrderRequest request,
            String status,
            String razorpayOrderId,
            String razorpayPaymentId) {
        String currency = validateCurrency(request.currency());
        String buyerGstin = normalizeGstin(request.buyerGstin());
        ensureNotInCancellationCooldown(request.customerEmail());
        ensureCodDailyLimit(request);
        if ("COD".equalsIgnoreCase(request.paymentMethod())) {
            if (request.deliveryPincode() == null || !request.deliveryPincode().matches("\\d{6}")) {
                throw new IllegalArgumentException("A valid delivery pincode is required for cash on delivery");
            }
            if (!pincodeService.lookup(request.deliveryPincode()).codAvailable()) {
                throw new IllegalArgumentException("Cash on delivery is not available for this pincode");
            }
        }

        long subtotalCents = 0;
        long discountCents = 0;
        List<OrderItem> orderItems = new ArrayList<>();
        List<PricedOrderItem> pricedItems = new ArrayList<>();
        Map<Long, Integer> availableStock = new HashMap<>();

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productRepository.findBySkuForUpdate(itemRequest.sku())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Product with SKU '" + itemRequest.sku() + "' was not found"));
            entityManager.refresh(product);
            int stockBefore = availableStock.computeIfAbsent(product.getId(), ignored -> product.getStockQty());
            if (stockBefore < itemRequest.quantity()) {
                throw new InsufficientStockException(itemRequest.sku());
            }

            BigDecimal unitPrice = unitPrice(product, currency);
            LinePricing pricing = priceLine(unitPrice, itemRequest.quantity());
            subtotalCents = Math.addExact(subtotalCents, pricing.netLineCents());
            discountCents = Math.addExact(discountCents, pricing.lineDiscountCents());
            int stockAfter = Math.subtractExact(stockBefore, itemRequest.quantity());
            availableStock.put(product.getId(), stockAfter);
            pricedItems.add(new PricedOrderItem(product, itemRequest.quantity(), stockBefore, stockAfter));
            orderItems.add(new OrderItem(
                    product,
                    itemRequest.quantity(),
                    unitPrice,
                    fromCents(pricing.unitDiscountCents()),
                    fromCents(pricing.lineDiscountCents())));
        }

        CheckoutQuote totals = calculateTotals(subtotalCents, discountCents, currency);
        ensureCodValueLimit(request, totals);
        TaxSplit taxSplit = calculateTaxSplit(totals.gstCents(), buyerGstin);
        String orderCode = generateOrderCode();
        for (PricedOrderItem item : pricedItems) {
            Product product = item.product();
            if (productRepository.decrementStock(product.getId(), item.quantity()) == 0) {
                throw new InsufficientStockException(product.getSku());
            }
            stockAuditLogRepository.save(new StockAuditLog(
                    orderCode,
                    product.getSku(),
                    "DEDUCT",
                    -item.quantity(),
                    item.stockBefore(),
                    item.stockAfter(),
                    "Stock reserved for order."));
        }

        Order order = new Order(
                orderCode,
                request.customerName(),
                request.customerEmail(),
                request.shippingAddress(),
                request.paymentMethod(),
                currency,
                totals.subtotal(),
                totals.gstAmount(),
                totals.shippingFee(),
                totals.grandTotal(),
                buyerGstin,
                taxSplit.type(),
                taxSplit.cgstCents(),
                taxSplit.sgstCents(),
                taxSplit.igstCents(),
                status);
        order.setRazorpayPayment(razorpayOrderId, razorpayPaymentId);
        orderItems.forEach(order::addItem);

        Order savedOrder = orderRepository.saveAndFlush(order);
        entityManager.refresh(savedOrder);
        return toReceipt(savedOrder);
    }

    private Product findProduct(String sku) {
        return productRepository.findBySku(sku)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Product with SKU '" + sku + "' was not found"));
    }

    private void ensureNotInCancellationCooldown(String customerEmail) {
        if (customerEmail == null || customerEmail.isBlank()) {
            return;
        }
        Instant now = Instant.now();
        long recentCancellations = orderRepository.countRecentCancelledOrders(
                customerEmail,
                now.minus(Duration.ofHours(24)));
        if (recentCancellations < MAX_CANCELLATIONS_PER_24H) {
            return;
        }
        long cancellationsInCooldownWindow = orderRepository.countRecentCancelledOrders(
                customerEmail,
                now.minus(Duration.ofMinutes(COOLDOWN_MINUTES)));
        if (cancellationsInCooldownWindow > 0) {
            throw new OrderPolicyException(
                    "Order activity is temporarily paused after 3 cancellations in the last 24 hours. "
                            + "Please wait 30 minutes after your most recent cancellation before creating "
                            + "or cancelling another order.");
        }
    }

    private void ensureCodDailyLimit(CreateOrderRequest request) {
        if (!"COD".equalsIgnoreCase(request.paymentMethod())
                || request.customerEmail() == null
                || request.customerEmail().isBlank()) {
            return;
        }
        long recentCodOrders = orderRepository.countRecentCodOrders(
                request.customerEmail(),
                Instant.now().minus(Duration.ofHours(24)));
        if (recentCodOrders >= MAX_COD_ORDERS_PER_24H) {
            throw new OrderPolicyException(
                    "Cash on delivery is limited to 2 orders per customer in 24 hours. "
                            + "Choose prepaid/online payment or try again later.");
        }
    }

    private void ensureCodValueLimit(CreateOrderRequest request, CheckoutQuote totals) {
        if ("COD".equalsIgnoreCase(request.paymentMethod())
                && "INR".equals(totals.currency())
                && toCents(totals.grandTotal()) > HIGH_VALUE_COD_LIMIT_PAISE) {
            throw new OrderPolicyException(
                    "Cash on delivery is unavailable for orders above ₹25,000. Select prepaid/online payment.");
        }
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

    private LinePricing priceLine(BigDecimal unitPrice, int quantity) {
        long unitPriceCents = toCents(unitPrice);
        int discountPercent = quantity >= 10 ? 15 : quantity >= 5 ? 8 : 0;
        long unitDiscountCents = percentageCents(unitPriceCents, discountPercent);
        long grossLineCents = Math.multiplyExact(unitPriceCents, quantity);
        long lineDiscountCents = percentageCents(grossLineCents, discountPercent);
        return new LinePricing(
                unitDiscountCents,
                lineDiscountCents,
                Math.subtractExact(grossLineCents, lineDiscountCents));
    }

    private long percentageCents(long cents, int percent) {
        return BigDecimal.valueOf(cents)
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                .longValueExact();
    }

    private CheckoutQuote calculateTotals(long subtotalCents, long discountCents, String currency) {
        long gstCents = percentageCents(subtotalCents, GST_RATE.intValueExact());
        long thresholdCents = toCents("INR".equals(currency)
                ? INR_FREE_SHIPPING_THRESHOLD
                : USD_FREE_SHIPPING_THRESHOLD);
        long shippingCents = subtotalCents >= thresholdCents
                ? 0
                : toCents("INR".equals(currency) ? INR_SHIPPING_FEE : USD_SHIPPING_FEE);
        long grandTotalCents = Math.addExact(Math.addExact(subtotalCents, gstCents), shippingCents);
        return new CheckoutQuote(
                fromCents(subtotalCents),
                fromCents(gstCents),
                fromCents(shippingCents),
                fromCents(grandTotalCents),
                fromCents(discountCents),
                gstCents,
                currency);
    }

    private TaxSplit calculateTaxSplit(long gstCents, String buyerGstin) {
        if (buyerGstin == null) {
            return new TaxSplit(null, 0, 0, 0);
        }
        if (buyerGstin.startsWith("33")) {
            long cgstCents = gstCents / 2;
            return new TaxSplit("CGST_SGST", cgstCents, gstCents - cgstCents, 0);
        }
        return new TaxSplit("IGST", 0, 0, gstCents);
    }

    private String normalizeGstin(String gstin) {
        if (gstin == null || gstin.isBlank()) {
            return null;
        }
        String normalized = gstin.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][1-9A-Z]Z[0-9A-Z]")) {
            throw new IllegalArgumentException("Buyer GSTIN must be a valid 15-character GSTIN");
        }
        return normalized;
    }

    private long toCents(BigDecimal value) {
        return value.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
    }

    private BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents, 2).setScale(2, RoundingMode.UNNECESSARY);
    }

    public record CheckoutQuote(
            BigDecimal subtotal,
            BigDecimal gstAmount,
            BigDecimal shippingFee,
            BigDecimal grandTotal,
            BigDecimal discountAmount,
            long gstCents,
            String currency) {
    }

    private record LinePricing(
            long unitDiscountCents,
            long lineDiscountCents,
            long netLineCents) {
    }

    private record PricedOrderItem(Product product, int quantity, int stockBefore, int stockAfter) {
    }

    private record TaxSplit(String type, long cgstCents, long sgstCents, long igstCents) {
    }

    @Transactional(readOnly = true)
    public OrderReceiptResponse getOrderByCode(String orderCode) {
        Order order = findOrder(orderCode);
        return toReceipt(order);
    }

    @Transactional(readOnly = true)
    public OrderTrackingResponse trackOrder(String orderCode) {
        Order order = findOrder(orderCode);
        return new OrderTrackingResponse(
                order.getOrderCode(),
                order.getFulfillmentStatus(),
                order.getStatusUpdatedAt(),
                statusNote(order),
                order.getCurrency(),
                order.getGrandTotal().setScale(2, RoundingMode.HALF_UP),
                order.canBeCancelled(LocalDateTime.now(), CANCELLATION_GRACE_MINUTES),
                order.getCancelledAt(),
                order.getCancellationNote(),
                order.getRefundStatus(),
                refundMessage(order),
                toItemSummaries(order));
    }

    private String statusNote(Order order) {
        return switch (order.getFulfillmentStatus()) {
            case "CREATED", "CONFIRMED" ->
                    "Your order is confirmed. Cancellation is available for 15 minutes or until packing begins.";
            case "PACKED" -> "Your order is packed and being prepared for dispatch.";
            case "SHIPPED" -> "Your order is on its way.";
            case "DELIVERED" -> "Your order has been delivered.";
            case "CANCELLED" -> order.getCancellationNote() == null
                    ? "This order has been cancelled."
                    : order.getCancellationNote();
            default -> "Order fulfillment status is being updated.";
        };
    }

    private String refundMessage(Order order) {
        if ("REFUND_PENDING".equals(order.getRefundStatus())) {
            return "Prepaid order cancelled; refund is pending processing.";
        }
        if ("CANCELLED".equals(order.getFulfillmentStatus())) {
            return "COD order cancelled; no refund is due.";
        }
        return null;
    }

    private Order findOrder(String orderCode) {
        return orderRepository.findByOrderCode(orderCode)
                .orElseThrow(() -> new ResourceNotFoundException("Order '" + orderCode + "' was not found"));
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
        long discountCents = order.getItems().stream()
                .mapToLong(item -> toCents(item.getLineDiscountSnapshot()))
                .sum();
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
                fromCents(discountCents),
                order.getBuyerGstin(),
                order.getTaxSplitType(),
                order.getCgstCents(),
                order.getSgstCents(),
                order.getIgstCents(),
                order.getStatus(),
                order.getFulfillmentStatus(),
                order.getStatusUpdatedAt(),
                order.getCreatedAt(),
                order.canBeCancelled(LocalDateTime.now(), CANCELLATION_GRACE_MINUTES),
                statusNote(order),
                order.getCancelledAt(),
                order.getCancellationNote(),
                order.getRefundStatus(),
                refundMessage(order),
                toItemSummaries(order));
    }

    private List<OrderItemSummary> toItemSummaries(Order order) {
        return order.getItems().stream()
                .map(item -> {
                    BigDecimal unitPrice = item.getUnitPriceSnapshot().setScale(2, RoundingMode.HALF_UP);
                    BigDecimal unitDiscount = item.getUnitDiscountSnapshot().setScale(2, RoundingMode.HALF_UP);
                    BigDecimal lineDiscount = item.getLineDiscountSnapshot().setScale(2, RoundingMode.HALF_UP);
                    BigDecimal lineGross = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity()))
                            .setScale(2, RoundingMode.HALF_UP);
                    int discountPercent = item.getQuantity() >= 10 ? 15 : item.getQuantity() >= 5 ? 8 : 0;
                    return new OrderItemSummary(
                            item.getProduct().getSku(),
                            item.getProduct().getName(),
                            item.getQuantity(),
                            unitPrice,
                            unitDiscount,
                            lineDiscount,
                            discountPercent,
                            lineGross.subtract(lineDiscount).setScale(2, RoundingMode.HALF_UP));
                })
                .toList();
    }
}
