package com.payguard.payments.payment;

public class OrderAlreadyPaidException extends RuntimeException {

    public OrderAlreadyPaidException(String orderReference) {
        super("Order " + orderReference + " has already been paid");
    }
}
