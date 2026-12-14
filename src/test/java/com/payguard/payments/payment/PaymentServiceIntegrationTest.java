package com.payguard.payments.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import com.payguard.payments.gateway.SimulatedPaymentGateway;
import com.payguard.payments.order.CustomerOrder;
import com.payguard.payments.order.OrderNotFoundException;
import com.payguard.payments.order.OrderRepository;
import com.payguard.payments.order.OrderStatus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class PaymentServiceIntegrationTest {

    private static final String GOOD_CARD = "tok_visa_4242";
    private static final String DECLINED_CARD = "tok_declined_insufficient_funds";

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private OrderRepository orders;

    @Autowired
    private PaymentRepository payments;

    @Autowired
    private SimulatedPaymentGateway gateway;

    @Test
    void capturesPaymentAndMarksOrderPaid() {
        CustomerOrder order = pendingOrder("49.99");

        PaymentResponse response = paymentService.pay(order.getId(), new PayRequest(new BigDecimal("49.99"), "USD", GOOD_CARD));

        assertThat(response.status()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(response.providerReference()).startsWith("ch_");
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PAID);
        assertThat(payments.countByOrderId(order.getId())).isEqualTo(1);
    }

    @Test
    void doesNotChargeAnOrderThatIsAlreadyPaid() {
        CustomerOrder order = pendingOrder("129.00");
        PayRequest request = new PayRequest(new BigDecimal("129.00"), "USD", GOOD_CARD);
        paymentService.pay(order.getId(), request);

        assertThatThrownBy(() -> paymentService.pay(order.getId(), request))
                .isInstanceOf(OrderAlreadyPaidException.class);

        assertThat(payments.countByOrderId(order.getId())).isEqualTo(1);
        assertThat(gateway.approvedChargesFor(order.getReference())).isEqualTo(1);
    }

    @Test
    void declinedCardLeavesOrderPending() {
        CustomerOrder order = pendingOrder("18.50");

        PaymentResponse response = paymentService.pay(order.getId(), new PayRequest(new BigDecimal("18.50"), "USD", DECLINED_CARD));

        assertThat(response.status()).isEqualTo(PaymentStatus.DECLINED);
        assertThat(response.declineReason()).isEqualTo("card_declined");
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void customerCanRetryWithAnotherCardAfterDecline() {
        CustomerOrder order = pendingOrder("310.75");

        paymentService.pay(order.getId(), new PayRequest(new BigDecimal("310.75"), "USD", DECLINED_CARD));
        PaymentResponse retry = paymentService.pay(order.getId(), new PayRequest(new BigDecimal("310.75"), "USD", GOOD_CARD));

        assertThat(retry.status()).isEqualTo(PaymentStatus.CAPTURED);
        assertThat(payments.countByOrderId(order.getId())).isEqualTo(2);
        assertThat(payments.countByOrderIdAndStatus(order.getId(), PaymentStatus.CAPTURED)).isEqualTo(1);
        assertThat(orders.findById(order.getId()).orElseThrow().getStatus()).isEqualTo(OrderStatus.PAID);
    }

    @Test
    void rejectsAmountThatDoesNotMatchOrderTotal() {
        CustomerOrder order = pendingOrder("49.99");

        assertThatThrownBy(() -> paymentService.pay(order.getId(), new PayRequest(new BigDecimal("4.99"), "USD", GOOD_CARD)))
                .isInstanceOf(PaymentRejectedException.class);

        assertThat(payments.countByOrderId(order.getId())).isZero();
        assertThat(gateway.approvedChargesFor(order.getReference())).isZero();
    }

    @Test
    void rejectsPaymentForCancelledOrder() {
        CustomerOrder order = pendingOrder("49.99");
        order.cancel();

        assertThatThrownBy(() -> paymentService.pay(order.getId(), new PayRequest(new BigDecimal("49.99"), "USD", GOOD_CARD)))
                .isInstanceOf(PaymentRejectedException.class);
    }

    @Test
    void unknownOrderIsNotFound() {
        assertThatThrownBy(() -> paymentService.pay(999_999L, new PayRequest(new BigDecimal("1.00"), "USD", GOOD_CARD)))
                .isInstanceOf(OrderNotFoundException.class);
    }

    private CustomerOrder pendingOrder(String total) {
        return orders.save(CustomerOrder.newPending("cust-test", new BigDecimal(total), "USD"));
    }
}
