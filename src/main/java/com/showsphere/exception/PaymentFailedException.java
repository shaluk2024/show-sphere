package com.showsphere.exception;

public class PaymentFailedException extends RuntimeException {
    public PaymentFailedException(String reason) {
        super("Payment processing failed: " + reason);
    }
}
