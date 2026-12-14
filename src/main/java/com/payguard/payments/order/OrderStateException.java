package com.payguard.payments.order;

/** The order is not in a state that allows the requested change. */
public class OrderStateException extends RuntimeException {

    public OrderStateException(String message) {
        super(message);
    }
}
