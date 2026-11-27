package com.innovationinventory.api.order;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    boolean existsByOrderCode(String orderCode);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByOrderCode(String orderCode);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByRazorpayPaymentId(String razorpayPaymentId);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);
}
