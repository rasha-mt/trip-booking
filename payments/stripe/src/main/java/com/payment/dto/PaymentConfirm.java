package com.payment.dto;

import com.payment.enums.PaymentStatus;

public record PaymentConfirm(
        PaymentStatus paymentStatus,
        String SessionId
) {
}
