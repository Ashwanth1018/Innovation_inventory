package com.innovationinventory.api.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    boolean existsByOrderCode(String orderCode);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.orderCode = :orderCode")
    Optional<Order> findByOrderCodeForUpdate(@Param("orderCode") String orderCode);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByRazorpayPaymentId(String razorpayPaymentId);

    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    @Query(value = """
            select count(*) from orders
            where lower(customer_email) = lower(:customerEmail)
              and lower(payment_method) = 'cod'
              and created_at >= :since
            """, nativeQuery = true)
    long countRecentCodOrders(
            @Param("customerEmail") String customerEmail,
            @Param("since") Instant since);

    @Query(value = """
            select count(*) from orders
            where lower(customer_email) = lower(:customerEmail)
              and fulfillment_status = 'CANCELLED'
              and cancelled_at >= :since
            """, nativeQuery = true)
    long countRecentCancelledOrders(
            @Param("customerEmail") String customerEmail,
            @Param("since") Instant since);
}
