package com.payguard.payments.payment;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import com.payguard.payments.gateway.ChargeRequest;
import com.payguard.payments.gateway.GatewayResult;
import com.payguard.payments.gateway.PaymentGateway;
import com.payguard.payments.order.CustomerOrder;
import com.payguard.payments.order.OrderNotFoundException;
import com.payguard.payments.order.OrderRepository;
import com.payguard.payments.order.OrderStatus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final PaymentGateway gateway;
    private final Clock clock;

    public PaymentService(OrderRepository orders, PaymentRepository payments, PaymentGateway gateway, Clock clock) {
        this.orders = orders;
        this.payments = payments;
        this.gateway = gateway;
        this.clock = clock;
    }

    /**
     * Charges the customer's card for the full order total and records the attempt.
     * An approved charge marks the order as paid; a declined one leaves it pending so the customer can retry.
     */
    @Transactional
    public PaymentResponse pay(Long orderId, PayRequest request) {
        CustomerOrder order = orders.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if (order.getStatus() == OrderStatus.PAID) {
            throw new OrderAlreadyPaidException(order.getReference());
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            throw new PaymentRejectedException("Order " + order.getReference() + " is cancelled");
        }
        if (request.amount().compareTo(order.getTotal()) != 0) {
            throw new PaymentRejectedException("Amount " + request.amount() + " does not match order total " + order.getTotal());
        }
        if (!order.getCurrency().equalsIgnoreCase(request.currency())) {
            throw new PaymentRejectedException("Currency " + request.currency() + " does not match order currency " + order.getCurrency());
        }

        GatewayResult result = gateway.charge(
                new ChargeRequest(order.getReference(), order.getTotal(), order.getCurrency(), request.cardToken()));

        Instant now = clock.instant();
        Payment payment;
        if (result.approved()) {
            payment = Payment.captured(order, order.getTotal(), order.getCurrency(), result.providerReference(), now);
            order.markPaid(now);
        } else {
            payment = Payment.declined(order, order.getTotal(), order.getCurrency(), result.declineReason(), now);
        }
        payments.save(payment);

        log.info("Payment {} for order {}: {}", payment.getId(), order.getReference(), payment.getStatus());
        return PaymentResponse.from(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> paymentsFor(Long orderId) {
        if (!orders.existsById(orderId)) {
            throw new OrderNotFoundException(orderId);
        }
        return payments.findByOrderId(orderId, Sort.by("createdAt", "id")).stream()
                .map(PaymentResponse::from)
                .toList();
    }
}
