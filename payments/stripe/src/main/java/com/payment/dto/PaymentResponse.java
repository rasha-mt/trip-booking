package com.payment.dto;

import com.payment.enums.PaymentMethod;
import com.payment.enums.PaymentStatus;

public record PaymentResponse(
        Long paymentId,
        PaymentResult paymentResult,
        PaymentStatus status
) {
}
