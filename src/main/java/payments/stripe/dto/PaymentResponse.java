package payments.stripe.dto;

import payments.stripe.enums.PaymentStatus;

public record PaymentResponse(
        Long paymentId,
        PaymentResult paymentResult,
        PaymentStatus status
) {
}
