package com.payguard.payments.payment;

/** The payment request does not fit the order (wrong amount, wrong currency, cancelled order). */
public class PaymentRejectedException extends RuntimeException {

    public PaymentRejectedException(String message) {
        super(message);
    }
}
