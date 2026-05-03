package com.showsphere.service;

import com.showsphere.exception.PaymentFailedException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * PaymentService
 *
 * In production: integrate with Stripe / Razorpay.
 * Validates payment token and returns transaction ID.
 */
@Service
@Slf4j
public class PaymentService {

    public String processPayment(String paymentToken, BigDecimal amount) {
        log.info("Processing payment of ₹{} with token: {}", amount, paymentToken);

        // TODO: Replace with actual payment gateway call
        // Example Stripe integration:
        //   Charge charge = Charge.create(Map.of(
        //       "amount", amount.multiply(BigDecimal.valueOf(100)).longValue(),
        //       "currency", "inr",
        //       "source", paymentToken
        //   ));

        // Simulate: reject invalid tokens
        if (paymentToken == null || paymentToken.length() < 5) {
            throw new PaymentFailedException("Invalid payment token provided.");
        }

        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("Payment successful. Transaction ID: {}", transactionId);
        return transactionId;
    }
}
