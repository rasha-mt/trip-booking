package com.payment.dto;

public record PaymentResult(
        String CheckoutLink,
        String checkoutSessionId

        ) {
}
