package com.payguard.payments.gateway;

/** Charges a card through the external payment provider. Every approved call moves real money. */
public interface PaymentGateway {

    GatewayResult charge(ChargeRequest request);
}
