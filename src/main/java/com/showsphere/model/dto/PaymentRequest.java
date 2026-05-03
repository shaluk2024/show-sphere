package com.showsphere.model.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PaymentRequest {
    @NotBlank
    private String bookingReference;

    @NotBlank
    private String paymentToken;         // Stripe/payment gateway token
}
