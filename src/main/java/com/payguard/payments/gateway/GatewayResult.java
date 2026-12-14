package com.payguard.payments.gateway;

public record GatewayResult(boolean approved, String providerReference, String declineReason) {

    public static GatewayResult approved(String providerReference) {
        return new GatewayResult(true, providerReference, null);
    }

    public static GatewayResult declined(String declineReason) {
        return new GatewayResult(false, null, declineReason);
    }
}
