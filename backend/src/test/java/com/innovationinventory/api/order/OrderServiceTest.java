package com.innovationinventory.api.order;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.OrderItemRequest;
import com.innovationinventory.api.product.Product;
import com.innovationinventory.api.product.ProductRepository;
import com.innovationinventory.api.shared.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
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
    private EntityManager entityManager;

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
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.of(product));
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
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);

        var receipt = orderService.createOrder(request("USD", 2));

        assertEquals(new BigDecimal("50.00"), receipt.subtotal());
        assertEquals(new BigDecimal("9.00"), receipt.gstAmount());
        assertEquals(new BigDecimal("12.00"), receipt.shippingFee());
        assertEquals(new BigDecimal("71.00"), receipt.grandTotal());
    }

    @Test
    void waivesUsdShippingAtThreshold() {
        stubProduct("USD", new BigDecimal("30.00"));
        stubSuccessfulPersistence();
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 2)).thenReturn(1);

        var receipt = orderService.createOrder(request("USD", 2));

        assertEquals(new BigDecimal("60.00"), receipt.subtotal());
        assertEquals(new BigDecimal("0.00"), receipt.shippingFee());
    }

    @Test
    void rejectsUnsupportedCurrencyBeforeLookingUpProducts() {
        assertThrows(IllegalArgumentException.class, () -> orderService.createOrder(request("EUR", 1)));

        verify(productRepository, never()).findBySku(anyString());
    }

    @Test
    void reportsMissingProductWithoutSavingOrder() {
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> orderService.createOrder(request("INR", 1)));

        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    @Test
    void reportsInsufficientStockWithoutSavingOrder() {
        when(product.getId()).thenReturn(17L);
        when(productRepository.findBySku("PART-01")).thenReturn(Optional.of(product));
        when(productRepository.decrementStock(17L, 1)).thenReturn(0);

        InsufficientStockException exception = assertThrows(
                InsufficientStockException.class,
                () -> orderService.createOrder(request("INR", 1)));

        assertEquals("Insufficient stock for SKU: PART-01", exception.getMessage());
        verify(orderRepository, never()).saveAndFlush(any(Order.class));
    }

    private CreateOrderRequest request(String currency, int quantity) {
        return new CreateOrderRequest(
                "Customer",
                "customer@example.com",
                "1 Main Street",
                "UPI",
                currency,
                List.of(new OrderItemRequest("PART-01", quantity)));
    }

    private void stubProduct(String currency, BigDecimal price) {
        when(product.getId()).thenReturn(17L);
        when(product.getSku()).thenReturn("PART-01");
        when(product.getName()).thenReturn("Computer Part");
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
