package com.payguard.payments.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import com.payguard.payments.gateway.GatewayResult;
import com.payguard.payments.gateway.PaymentGateway;
import com.payguard.payments.order.CustomerOrder;
import com.payguard.payments.order.OrderRepository;
import com.payguard.payments.order.OrderStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-28T10:15:30Z"), ZoneOffset.UTC);

    @Mock
    private OrderRepository orders;

    @Mock
    private PaymentRepository payments;

    @Mock
    private PaymentGateway gateway;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(orders, payments, gateway, FIXED_CLOCK);
    }

    @Test
    void approvedChargeMarksOrderPaid() {
        CustomerOrder order = CustomerOrder.newPending("cust-1", new BigDecimal("20.00"), "USD");
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        when(gateway.charge(any())).thenReturn(GatewayResult.approved("ch_test"));

        PaymentResponse response = service.pay(1L, new PayRequest(new BigDecimal("20.00"), "USD", "tok_visa"));

        assertThat(response.status()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(order.getPaidAt()).isEqualTo(FIXED_CLOCK.instant());
        verify(payments).save(any(Payment.class));
    }

    @Test
    void paidOrderIsNeverSentToTheGateway() {
        CustomerOrder order = CustomerOrder.newPending("cust-1", new BigDecimal("20.00"), "USD");
        order.markPaid(FIXED_CLOCK.instant());
        when(orders.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.pay(1L, new PayRequest(new BigDecimal("20.00"), "USD", "tok_visa")))
                .isInstanceOf(OrderAlreadyPaidException.class);

        verify(gateway, never()).charge(any());
        verify(payments, never()).save(any());
    }

    @Test
    void currencyMismatchIsRejectedBeforeCharging() {
        CustomerOrder order = CustomerOrder.newPending("cust-1", new BigDecimal("20.00"), "USD");
        when(orders.findById(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service.pay(1L, new PayRequest(new BigDecimal("20.00"), "EUR", "tok_visa")))
                .isInstanceOf(PaymentRejectedException.class);

        verify(gateway, never()).charge(any());
    }
}
