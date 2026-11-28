package com.innovationinventory.api.order;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.innovationinventory.api.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPriceSnapshot;

    @Column(name = "unit_discount_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitDiscountSnapshot;

    @Column(name = "line_discount_snapshot", nullable = false, precision = 10, scale = 2)
    private BigDecimal lineDiscountSnapshot;

    protected OrderItem() {
    }

    OrderItem(
            Product product,
            int quantity,
            BigDecimal unitPriceSnapshot,
            BigDecimal unitDiscountSnapshot,
            BigDecimal lineDiscountSnapshot) {
        this.product = product;
        this.quantity = quantity;
        this.unitPriceSnapshot = unitPriceSnapshot;
        this.unitDiscountSnapshot = unitDiscountSnapshot;
        this.lineDiscountSnapshot = lineDiscountSnapshot;
    }

    void setOrder(Order order) {
        this.order = order;
    }

    public Product getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public BigDecimal getUnitPriceSnapshot() {
        return unitPriceSnapshot;
    }

    public BigDecimal getUnitDiscountSnapshot() {
        return unitDiscountSnapshot;
    }

    public BigDecimal getLineDiscountSnapshot() {
        return lineDiscountSnapshot;
    }
}
