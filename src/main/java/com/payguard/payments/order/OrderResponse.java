package com.payguard.payments.order;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderResponse(
        Long id,
        String reference,
        String customerRef,
        BigDecimal total,
        String currency,
        OrderStatus status,
        Instant createdAt,
        Instant paidAt) {

    public static OrderResponse from(CustomerOrder order) {
        return new OrderResponse(
                order.getId(),
                order.getReference(),
                order.getCustomerRef(),
                order.getTotal(),
                order.getCurrency(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getPaidAt());
    }
}
