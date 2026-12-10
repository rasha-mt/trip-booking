package payments.stripe.dto;

import payments.stripe.enums.PaymentStatus;

public record PaymentConfirm(
        PaymentStatus paymentStatus,
        String SessionId
) {
}
