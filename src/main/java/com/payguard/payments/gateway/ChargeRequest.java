package com.payguard.payments.gateway;

import java.math.BigDecimal;

public record ChargeRequest(String orderReference, BigDecimal amount, String currency, String cardToken) {
}
