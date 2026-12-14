package com.payguard.payments.gateway;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Stand-in for the card provider in local and CI environments.
 * Tokens starting with "tok_declined" are declined; every other token is approved.
 * Keeps a count of approved charges per order so tests can check what the customer was billed.
 */
@Component
public class SimulatedPaymentGateway implements PaymentGateway {

    private static final Logger log = LoggerFactory.getLogger(SimulatedPaymentGateway.class);

    private final long latencyMs;
    private final Map<String, AtomicInteger> approvedCharges = new ConcurrentHashMap<>();

    public SimulatedPaymentGateway(@Value("${payguard.gateway.latency-ms:120}") long latencyMs) {
        this.latencyMs = latencyMs;
    }

    @Override
    public GatewayResult charge(ChargeRequest request) {
        simulateNetworkRoundTrip();

        if (request.cardToken().startsWith("tok_declined")) {
            log.info("Gateway declined {} {} for {}", request.amount(), request.currency(), request.orderReference());
            return GatewayResult.declined("card_declined");
        }

        approvedCharges.computeIfAbsent(request.orderReference(), ref -> new AtomicInteger()).incrementAndGet();
        String providerReference = "ch_" + UUID.randomUUID().toString().replace("-", "").substring(0, 20);
        log.info("Gateway approved {} {} for {} as {}", request.amount(), request.currency(), request.orderReference(), providerReference);
        return GatewayResult.approved(providerReference);
    }

    /** Number of approved charges the provider has taken for an order. */
    public int approvedChargesFor(String orderReference) {
        AtomicInteger count = approvedCharges.get(orderReference);
        return count == null ? 0 : count.get();
    }

    private void simulateNetworkRoundTrip() {
        if (latencyMs <= 0) {
            return;
        }
        try {
            Thread.sleep(latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling the payment gateway", e);
        }
    }
}
