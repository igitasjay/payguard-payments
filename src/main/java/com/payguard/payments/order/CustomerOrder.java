package com.payguard.payments.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(name = "customer_ref", nullable = false, length = 80)
    private String customerRef;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected CustomerOrder() {
        // for JPA
    }

    private CustomerOrder(String reference, String customerRef, BigDecimal total, String currency, Instant createdAt) {
        this.reference = reference;
        this.customerRef = customerRef;
        this.total = total;
        this.currency = currency.toUpperCase(Locale.ROOT);
        this.status = OrderStatus.PENDING;
        this.createdAt = createdAt;
    }

    public static CustomerOrder newPending(String customerRef, BigDecimal total, String currency) {
        String reference = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return new CustomerOrder(reference, customerRef, total, currency, Instant.now());
    }

    public void markPaid(Instant when) {
        this.status = OrderStatus.PAID;
        this.paidAt = when;
    }

    public void cancel() {
        this.status = OrderStatus.CANCELLED;
    }

    public Long getId() {
        return id;
    }

    public String getReference() {
        return reference;
    }

    public String getCustomerRef() {
        return customerRef;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getCurrency() {
        return currency;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }
}
