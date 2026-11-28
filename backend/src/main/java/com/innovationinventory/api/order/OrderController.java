package com.innovationinventory.api.order;

import com.innovationinventory.api.dto.CreateOrderRequest;
import com.innovationinventory.api.dto.CancelOrderRequest;
import com.innovationinventory.api.dto.OrderReceiptResponse;
import com.innovationinventory.api.dto.OrderTrackingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/api/orders")
    public ResponseEntity<OrderReceiptResponse> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.createOrder(request));
    }

    @GetMapping("/api/orders/{orderCode}")
    public OrderReceiptResponse getOrder(@PathVariable String orderCode) {
        return orderService.getOrderByCode(orderCode);
    }

    @PostMapping("/api/orders/{orderCode}/cancel")
    public OrderReceiptResponse cancelOrder(
            @PathVariable String orderCode,
            @Valid @RequestBody(required = false) CancelOrderRequest request) {
        return orderService.cancelOrder(orderCode, request == null ? null : request.reason());
    }

    @GetMapping("/api/orders/{orderCode}/track")
    public OrderTrackingResponse trackOrder(@PathVariable String orderCode) {
        return orderService.trackOrder(orderCode);
    }
}
