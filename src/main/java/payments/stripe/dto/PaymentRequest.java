package payments.stripe.dto;

import java.math.BigDecimal;

public record PaymentRequest(
        Long BookingId,
        String BookingName,
        BigDecimal amount,
        String currency,
        Long customerId,
        String customerName,
        String customerEmail
) {
}
