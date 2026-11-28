package com.innovationinventory.api.order;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.OrderItemRequest;
import com.innovationinventory.api.product.Product;
import com.innovationinventory.api.product.ProductRepository;
import com.innovationinventory.api.shared.ResourceNotFoundException;
import com.innovationinventory.api.shipping.PincodeService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private StockAuditLogRepository stockAuditLogRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private PincodeService pincodeService;

    @InjectMocks
    private OrderService orderService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = org.mockito.Mockito.mock(Product.class);
    }

    @Test
    void createsInrReceiptWithGstAndFreeShippingAtThreshold() {
        stubProduct("INR", new BigDecimal("2500.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);

        var receipt = orderService.createOrder(request("INR", 2));

        assertEquals("INR", receipt.currency());
        assertEquals(new BigDecimal("5000.00"), receipt.subtotal());
        assertEquals(new BigDecimal("900.00"), receipt.gstAmount());
        assertEquals(new BigDecimal("0.00"), receipt.shippingFee());
        assertEquals(new BigDecimal("5900.00"), receipt.grandTotal());
        assertEquals("CONFIRMED", receipt.status());
        assertTrue(receipt.orderCode().matches("INV-2026-\\d{4}"));
        assertEquals("PART-01", receipt.items().getFirst().sku());
        assertEquals(new BigDecimal("2500.00"), receipt.items().getFirst().unitPrice());
        assertEquals(new BigDecimal("5000.00"), receipt.items().getFirst().lineTotal());
        verify(productRepository).decrementStock(17L, 2);
    }

    @Test
    void createsUsdReceiptWithShippingBelowThreshold() {
        stubProduct("USD", new BigDecimal("25.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);

        var receipt = orderService.createOrder(request("USD", 2));

        assertEquals(new BigDecimal("50.00"), receipt.subtotal());
        assertEquals(new BigDecimal("9.00"), receipt.gstAmount());
        assertEquals(new BigDecimal("12.00"), receipt.shippingFee());
        assertEquals(new BigDecimal("71.00"), receipt.grandTotal());
    }

    @Test
    void appliesEightPercentBulkDiscountBeforeTaxAndShipping() {
        stubProduct("INR", new BigDecimal("100.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 5)).thenReturn(1);

        var receipt = orderService.createOrder(request("INR", 5));

        assertEquals(new BigDecimal("460.00"), receipt.subtotal());
        assertEquals(new BigDecimal("82.80"), receipt.gstAmount());
        assertEquals(new BigDecimal("40.00"), receipt.discountAmount());
        assertEquals(8, receipt.items().getFirst().bulkDiscountPercent());
        assertEquals(new BigDecimal("460.00"), receipt.items().getFirst().lineTotal());
    }

    @Test
    void quoteRecomputesBulkDiscountBeforeGst() {
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.of(product));
        when(product.getStockQty()).thenReturn(10);
        when(product.getPriceInr()).thenReturn(new BigDecimal("100.00"));

        var quote = orderService.quoteOrder(request("INR", 5));

        assertEquals(new BigDecimal("460.00"), quote.subtotal());
        assertEquals(new BigDecimal("82.80"), quote.gstAmount());
        assertEquals(new BigDecimal("741.80"), quote.grandTotal());
    }

    @Test
    void appliesFifteenPercentDiscountForTenOrMoreUnitsAndUsesGstinTaxSplit() {
        stubProduct("INR", new BigDecimal("1000.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 10)).thenReturn(1);

        var receipt = orderService.createOrder(request("INR", 10, "33ABCDE1234F1Z5"));

        assertEquals(new BigDecimal("8500.00"), receipt.subtotal());
        assertEquals(new BigDecimal("1530.00"), receipt.gstAmount());
        assertEquals(new BigDecimal("1500.00"), receipt.discountAmount());
        assertEquals("CGST_SGST", receipt.taxSplitType());
        assertEquals(76500, receipt.cgstCents());
        assertEquals(76500, receipt.sgstCents());
        assertEquals(15, receipt.items().getFirst().bulkDiscountPercent());
    }

    @Test
    void createsB2cReceiptWithoutGstinTaxSplit() {
        stubProduct("INR", new BigDecimal("100.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 1)).thenReturn(1);

        var receipt = orderService.createOrder(request("INR", 1));

        assertNull(receipt.buyerGstin());
        assertNull(receipt.taxSplitType());
        assertEquals(0, receipt.cgstCents());
        assertEquals(0, receipt.sgstCents());
        assertEquals(0, receipt.igstCents());
    }

    @Test
    void usesIgstForGstinRegisteredOutsideState33() {
        stubProduct("INR", new BigDecimal("1000.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 10)).thenReturn(1);

        var receipt = orderService.createOrder(request("INR", 10, "27ABCDE1234F1Z5"));

        assertEquals("27ABCDE1234F1Z5", receipt.buyerGstin());
        assertEquals("IGST", receipt.taxSplitType());
        assertEquals(0, receipt.cgstCents());
        assertEquals(0, receipt.sgstCents());
        assertEquals(153000, receipt.igstCents());
    }

    @Test
    void rejectsInvalidGstinBeforeLookingUpProducts() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(request("INR", 1, "NOT-A-GSTIN")));

        assertTrue(exception.getMessage().contains("valid 15-character GSTIN"));
        verify(productRepository, never()).findBySkuForUpdate(anyString());
    }

    @Test
    void waivesUsdShippingAtThreshold() {
        stubProduct("USD", new BigDecimal("30.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);

        var receipt = orderService.createOrder(request("USD", 2));

        assertEquals(new BigDecimal("60.00"), receipt.subtotal());
        assertEquals(new BigDecimal("0.00"), receipt.shippingFee());
    }

    @Test
    void rejectsUnsupportedCurrencyBeforeLookingUpProducts() {
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(request("EUR", 1)));

        verify(productRepository, never()).findBySkuForUpdate(anyString());
    }

    @Test
    void reportsMissingProductWithoutSavingOrder() {
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(request("INR", 1)));

        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void rejectsInsufficientRequestedQuantityBeforeReservingStock() {
        when(product.getStockQty()).thenReturn(1);
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));

        assertThrows(
                InsufficientStockException.class,
                () -> orderService.createOrder(request("INR", 2)));

        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
        verify(stockAuditLogRepository, never()).save(any(StockAuditLog.class));
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void reportsInsufficientStockWithoutSavingOrder() {
        when(product.getId()).thenReturn(17L);
        when(product.getSku()).thenReturn("PART-01");
        when(product.getStockQty()).thenReturn(1);
        when(product.getPriceInr()).thenReturn(new BigDecimal("100.00"));
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 1)).thenReturn(0);

        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> orderService.createOrder(request("INR", 1)));

        assertEquals("Insufficient stock for SKU: PART-01", exception.getMessage());
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void rejectsCodOrderWhenPincodeIsNotServiceable() {
        when(pincodeService.lookup("560001")).thenReturn(
                new PincodeService.PincodeAvailability("560001", true, false, 3, 5, "Bengaluru Hub"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> orderService.createOrder(request("INR", 1, null, "COD")));

        assertEquals("Cash on delivery is not available for this pincode", exception.getMessage());
        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
    }

    @Test
    void cancellationRestoresStockAndMarksCodRefundNotApplicable() {
        Order order = orderForCancellation("CONFIRMED", "CONFIRMED", "COD", 2);
        stubCancellationProduct();
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.incrementStock(17L, 2)).thenReturn(1);
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        var receipt = orderService.cancelOrder(order.getOrderCode(), "Customer requested cancellation");

        assertEquals("CANCELLED", receipt.fulfillmentStatus());
        assertEquals("Customer requested cancellation", receipt.cancellationNote());
        assertEquals("Customer requested cancellation", receipt.statusNote());
        assertEquals("NOT_APPLICABLE", receipt.refundStatus());
        assertEquals("COD order cancelled; no refund is due.", receipt.refundMessage());
        assertTrue(receipt.cancelledAt() != null);
        verify(productRepository).incrementStock(17L, 2);
    }

    @Test
    void cancelsCreatedOrderWithinGraceWindow() {
        Order order = orderForCancellation("CREATED", "CONFIRMED", "COD", 1);
        stubCancellationProduct();
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.incrementStock(17L, 2)).thenReturn(1);
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        var receipt = orderService.cancelOrder(order.getOrderCode(), null);

        assertEquals("CANCELLED", receipt.fulfillmentStatus());
        assertEquals("NOT_APPLICABLE", receipt.refundStatus());
        verify(productRepository).incrementStock(17L, 2);
    }

    @Test
    void cancellationOfPrepaidOrderMarksRefundPending() {
        Order order = orderForCancellation("CONFIRMED", "PAID", "CARD", 2);
        stubCancellationProduct();
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.incrementStock(17L, 2)).thenReturn(1);
        when(orderRepository.saveAndFlush(order)).thenReturn(order);

        var receipt = orderService.cancelOrder(order.getOrderCode(), null);

        assertEquals("REFUND_PENDING", receipt.refundStatus());
        assertEquals("Prepaid order cancelled; refund is pending processing.", receipt.refundMessage());
        assertEquals("Cancelled by customer.", receipt.cancellationNote());
        verify(productRepository).incrementStock(17L, 2);
    }

    @Test
    void rejectsCancellationAfterShipment() {
        assertCancellationRejected("SHIPPED", "Order has already shipped and cannot be cancelled.");
    }

    @Test
    void rejectsCancellationAfterDelivery() {
        assertCancellationRejected("DELIVERED", "Delivered orders cannot be cancelled.");
    }

    @Test
    void rejectsRepeatedCancellation() {
        assertCancellationRejected("CANCELLED", "Order has already been cancelled.");
    }

    @Test
    void rejectsPackedOrderWithPackLock() {
        assertCancellationRejected(
                "PACKED",
                "Order is PACK_LOCKED because packing has started; cancellation is unavailable.");
    }

    @Test
    void rejectsCancellationAfterFifteenMinuteGraceWindow() {
        Order order = orderForCancellation("CONFIRMED", "CONFIRMED", "COD", 16);
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.cancelOrder(order.getOrderCode(), null));

        assertEquals(
                "The 15-minute cancellation grace window has expired or this order is not yet cancellable.",
                exception.getMessage());
        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    @Test
    void recordsDeductAndRestoreStockAuditEntries() {
        stubProduct("INR", new BigDecimal("100.00"));
        when(product.getStockQty()).thenReturn(10, 8);
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);
        var receipt = orderService.createOrder(request("INR", 2));
        var createdOrder = org.mockito.ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).saveAndFlush(createdOrder.capture());
        Order persistedOrder = createdOrder.getValue();

        when(orderRepository.findByOrderCodeForUpdate(persistedOrder.getOrderCode()))
                .thenReturn(Optional.of(persistedOrder));
        when(productRepository.incrementStock(17L, 2)).thenReturn(1);
        when(orderRepository.saveAndFlush(persistedOrder)).thenReturn(persistedOrder);
        orderService.cancelOrder(receipt.orderCode(), null);

        var auditCaptor = org.mockito.ArgumentCaptor.forClass(StockAuditLog.class);
        verify(stockAuditLogRepository, org.mockito.Mockito.times(2)).save(auditCaptor.capture());
        List<StockAuditLog> auditEntries = auditCaptor.getAllValues();
        assertEquals("DEDUCT", auditEntries.get(0).getAction());
        assertEquals(-2, auditEntries.get(0).getQuantityDelta());
        assertEquals(10, auditEntries.get(0).getStockBefore());
        assertEquals(8, auditEntries.get(0).getStockAfter());
        assertEquals("RESTORE", auditEntries.get(1).getAction());
        assertEquals(2, auditEntries.get(1).getQuantityDelta());
        assertEquals(8, auditEntries.get(1).getStockBefore());
        assertEquals(10, auditEntries.get(1).getStockAfter());
    }

    @Test
    void allowsCodOrderAtExactlyTwentyFiveThousandRupees() {
        stubProduct("INR", new BigDecimal("21186.44"));
        when(product.getStockQty()).thenReturn(10);
        stubSuccessfulPersistence();
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 1)).thenReturn(1);
        when(pincodeService.lookup("560001")).thenReturn(
                new PincodeService.PincodeAvailability("560001", true, true, 3, 5, "Bengaluru Hub"));

        var receipt = orderService.createOrder(request("INR", 1, null, "COD"));

        assertEquals(new BigDecimal("25000.00"), receipt.grandTotal());
    }

    @Test
    void blocksCodOrderWhenDailyCapHasBeenReached() {
        when(orderRepository.countRecentCodOrders(anyString(), any(Instant.class))).thenReturn(2L);

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.createOrder(request("INR", 1, null, "COD")));

        assertTrue(exception.getMessage().contains("limited to 2 orders"));
        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
    }

    @Test
    void blocksHighValueCodOrderAndRequestsPrepaidPayment() {
        when(product.getPriceInr()).thenReturn(new BigDecimal("26000.00"));
        when(product.getStockQty()).thenReturn(10);
        when(productRepository.findBySkuForUpdate("PART-01")).thenReturn(Optional.of(product));
        when(pincodeService.lookup("560001")).thenReturn(
                new PincodeService.PincodeAvailability("560001", true, true, 3, 5, "Bengaluru Hub"));

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.createOrder(request("INR", 1, null, "COD")));

        assertTrue(exception.getMessage().contains("above ₹25,000"));
        verify(productRepository, never()).decrementStock(anyLong(), anyInt());
    }

    @Test
    void blocksOrderCreationDuringCancellationCooldown() {
        when(orderRepository.countRecentCancelledOrders(anyString(), any(Instant.class)))
                .thenReturn(3L, 1L);

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.createOrder(request("INR", 1)));

        assertTrue(exception.getMessage().contains("Please wait 30 minutes"));
        verify(productRepository, never()).findBySkuForUpdate(anyString());
    }

    @Test
    void blocksCancellationDuringCancellationCooldown() {
        Order order = orderForCancellation("CONFIRMED", "CONFIRMED", "COD", 1);
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));
        when(orderRepository.countRecentCancelledOrders(anyString(), any(Instant.class)))
                .thenReturn(3L, 1L);

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.cancelOrder(order.getOrderCode(), null));

        assertTrue(exception.getMessage().contains("Please wait 30 minutes"));
        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    private CreateOrderRequest request(String currency, int quantity) {
        return request(currency, quantity, null);
    }

    private CreateOrderRequest request(String currency, int quantity, String buyerGstin) {
        return request(currency, quantity, buyerGstin, "UPI");
    }

    private CreateOrderRequest request(String currency, int quantity, String buyerGstin, String paymentMethod) {
        return new CreateOrderRequest(
                "Customer",
                "customer@example.com",
                "1 Main Street",
                "560001",
                buyerGstin,
                paymentMethod,
                currency,
                List.of(new OrderItemRequest("PART-01", quantity)));
    }

    private Order orderForCancellation(String fulfillmentStatus, String status, String paymentMethod) {
        return orderForCancellation(fulfillmentStatus, status, paymentMethod, 1);
    }

    private Order orderForCancellation(
            String fulfillmentStatus,
            String status,
            String paymentMethod,
            int ageMinutes) {
        Order order = new Order(
                "INV-2026-1234",
                "Customer",
                "customer@example.com",
                "1 Main Street",
                paymentMethod,
                "INR",
                new BigDecimal("200.00"),
                new BigDecimal("36.00"),
                BigDecimal.ZERO,
                new BigDecimal("236.00"),
                null,
                null,
                0,
                0,
                0,
                status);
        if ("CANCELLED".equals(fulfillmentStatus)) {
            order.cancel("Already cancelled.", false, LocalDateTime.now());
        } else {
            order.updateFulfillmentStatus(fulfillmentStatus);
        }
        order.setCreatedAt(LocalDateTime.now().minus(ageMinutes, ChronoUnit.MINUTES));
        order.addItem(new OrderItem(
                product,
                2,
                new BigDecimal("100.00"),
                BigDecimal.ZERO,
                BigDecimal.ZERO));
        return order;
    }

    private void stubCancellationProduct() {
        when(product.getId()).thenReturn(17L);
        when(product.getSku()).thenReturn("PART-01");
    }

    private void assertCancellationRejected(String fulfillmentStatus, String expectedMessage) {
        Order order = orderForCancellation(fulfillmentStatus, "PAID", "CARD");
        when(orderRepository.findByOrderCodeForUpdate(order.getOrderCode())).thenReturn(Optional.of(order));

        OrderPolicyException exception = assertThrows(
                OrderPolicyException.class,
                () -> orderService.cancelOrder(order.getOrderCode(), null));

        assertEquals(expectedMessage, exception.getMessage());
        verify(productRepository, never()).incrementStock(anyLong(), anyInt());
    }

    private void stubProduct(String currency, BigDecimal price) {
        when(product.getId()).thenReturn(17L);
        when(product.getSku()).thenReturn("PART-01");
        when(product.getName()).thenReturn("Computer Part");
        when(product.getStockQty()).thenReturn(100);
        if ("INR".equals(currency)) {
            when(product.getPriceInr()).thenReturn(price);
        } else {
            when(product.getPriceUsd()).thenReturn(price);
        }
    }

    private void stubSuccessfulPersistence() {
        when(orderRepository.existsByOrderCode(anyString())).thenReturn(false);
        when(orderRepository.saveAndFlush(any(Order.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }
}
