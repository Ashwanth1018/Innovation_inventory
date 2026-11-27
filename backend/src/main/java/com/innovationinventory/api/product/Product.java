package com.innovationinventory.api.product;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String sku;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 50)
    private String category;

    @Column(nullable = false, length = 60)
    private String brand;

    @Column(name = "price_inr", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceInr;

    @Column(name = "price_usd", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceUsd;

    @Column(name = "stock_qty", nullable = false)
    private int stockQty;

    @Column(name = "warranty_months", nullable = false)
    private int warrantyMonths;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "specs_json", nullable = false, columnDefinition = "json")
    private Map<String, Object> specs;

    @Column(name = "compatibility_note", columnDefinition = "text")
    private String compatibilityNote;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected Product() {
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public String getBrand() {
        return brand;
    }

    public BigDecimal getPriceInr() {
        return priceInr;
    }

    public BigDecimal getPriceUsd() {
        return priceUsd;
    }

    public int getStockQty() {
        return stockQty;
    }

    public int getWarrantyMonths() {
        return warrantyMonths;
    }

    public Map<String, Object> getSpecs() {
        return specs;
    }

    public String getCompatibilityNote() {
        return compatibilityNote;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
