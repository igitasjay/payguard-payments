package com.payguard.payments.payment;

import java.math.BigDecimal;
import java.time.Instant;

import com.payguard.payments.order.CustomerOrder;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One attempt to pay an order. A declined attempt is kept so the customer can retry with another card. */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(name = "provider_reference", length = 64)
    private String providerReference;

    @Column(name = "decline_reason", length = 64)
    private String declineReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Payment() {
        // for JPA
    }

    private Payment(CustomerOrder order, BigDecimal amount, String currency, PaymentStatus status,
                    String providerReference, String declineReason, Instant createdAt) {
        this.order = order;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.providerReference = providerReference;
        this.declineReason = declineReason;
        this.createdAt = createdAt;
    }

    public static Payment captured(CustomerOrder order, BigDecimal amount, String currency, String providerReference, Instant when) {
        return new Payment(order, amount, currency, PaymentStatus.CAPTURED, providerReference, null, when);
    }

    public static Payment declined(CustomerOrder order, BigDecimal amount, String currency, String declineReason, Instant when) {
        return new Payment(order, amount, currency, PaymentStatus.DECLINED, null, declineReason, when);
    }

    public Long getId() {
        return id;
    }

    public CustomerOrder getOrder() {
        return order;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public String getDeclineReason() {
        return declineReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
