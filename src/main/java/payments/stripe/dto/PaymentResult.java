package payments.stripe.dto;

public record PaymentResult(
        String CheckoutLink,
        String checkoutSessionId

        ) {
}
