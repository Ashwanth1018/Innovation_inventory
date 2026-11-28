package com.innovationinventory.api.order;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_code", nullable = false, unique = true, length = 32)
    private String orderCode;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 150)
    private String customerEmail;

    @Column(name = "shipping_address", nullable = false, columnDefinition = "text")
    private String shippingAddress;

    @Column(name = "payment_method", nullable = false, length = 40)
    private String paymentMethod;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "gst_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal gstAmount;

    @Column(name = "shipping_fee", nullable = false, precision = 10, scale = 2)
    private BigDecimal shippingFee;

    @Column(name = "grand_total", nullable = false, precision = 10, scale = 2)
    private BigDecimal grandTotal;

    @Column(name = "buyer_gstin", length = 15)
    private String buyerGstin;

    @Column(name = "tax_split_type", length = 12)
    private String taxSplitType;

    @Column(name = "cgst_cents", nullable = false)
    private long cgstCents;

    @Column(name = "sgst_cents", nullable = false)
    private long sgstCents;

    @Column(name = "igst_cents", nullable = false)
    private long igstCents;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "fulfillment_status", nullable = false, length = 20)
    private String fulfillmentStatus;

    @Column(name = "status_updated_at", nullable = false)
    private LocalDateTime statusUpdatedAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancellation_note", length = 255)
    private String cancellationNote;

    @Column(name = "refund_status", nullable = false, length = 24)
    private String refundStatus;

    @Column(name = "razorpay_order_id", length = 64)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 64)
    private String razorpayPaymentId;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    Order(
            String orderCode,
            String customerName,
            String customerEmail,
            String shippingAddress,
            String paymentMethod,
            String currency,
            BigDecimal subtotal,
            BigDecimal gstAmount,
            BigDecimal shippingFee,
            BigDecimal grandTotal,
            String buyerGstin,
            String taxSplitType,
            long cgstCents,
            long sgstCents,
            long igstCents,
            String status) {
        this.orderCode = orderCode;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.shippingAddress = shippingAddress;
        this.paymentMethod = paymentMethod;
        this.currency = currency;
        this.subtotal = subtotal;
        this.gstAmount = gstAmount;
        this.shippingFee = shippingFee;
        this.grandTotal = grandTotal;
        this.buyerGstin = buyerGstin;
        this.taxSplitType = taxSplitType;
        this.cgstCents = cgstCents;
        this.sgstCents = sgstCents;
        this.igstCents = igstCents;
        this.status = status;
        this.fulfillmentStatus = "CONFIRMED";
        this.statusUpdatedAt = LocalDateTime.now();
        this.createdAt = LocalDateTime.now();
        this.refundStatus = "NOT_APPLICABLE";
    }

    void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    void setRazorpayPayment(String razorpayOrderId, String razorpayPaymentId) {
        this.razorpayOrderId = razorpayOrderId;
        this.razorpayPaymentId = razorpayPaymentId;
    }

    boolean canBeCancelled(LocalDateTime now, int graceMinutes) {
        return ("CREATED".equals(fulfillmentStatus) || "CONFIRMED".equals(fulfillmentStatus))
                && createdAt != null
                && !createdAt.plus(graceMinutes, ChronoUnit.MINUTES).isBefore(now);
    }

    void updateFulfillmentStatus(String fulfillmentStatus) {
        this.fulfillmentStatus = fulfillmentStatus;
        this.statusUpdatedAt = LocalDateTime.now();
    }

    void cancel(String note, boolean refundPending, LocalDateTime now) {
        this.fulfillmentStatus = "CANCELLED";
        this.statusUpdatedAt = now;
        this.cancelledAt = now;
        this.cancellationNote = note;
        this.refundStatus = refundPending ? "REFUND_PENDING" : "NOT_APPLICABLE";
    }

    void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getOrderCode() {
        return orderCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public BigDecimal getGstAmount() {
        return gstAmount;
    }

    public BigDecimal getShippingFee() {
        return shippingFee;
    }

    public BigDecimal getGrandTotal() {
        return grandTotal;
    }

    public String getStatus() {
        return status;
    }

    public String getBuyerGstin() {
        return buyerGstin;
    }

    public String getTaxSplitType() {
        return taxSplitType;
    }

    public long getCgstCents() {
        return cgstCents;
    }

    public long getSgstCents() {
        return sgstCents;
    }

    public long getIgstCents() {
        return igstCents;
    }

    public String getFulfillmentStatus() {
        return fulfillmentStatus;
    }

    public LocalDateTime getStatusUpdatedAt() {
        return statusUpdatedAt;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public String getCancellationNote() {
        return cancellationNote;
    }

    public String getRefundStatus() {
        return refundStatus;
    }

    public String getRazorpayOrderId() {
        return razorpayOrderId;
    }

    public String getRazorpayPaymentId() {
        return razorpayPaymentId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }
}
