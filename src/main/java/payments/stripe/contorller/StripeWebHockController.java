package payments.stripe.contorller;

import com.stripe.exception.SignatureVerificationException;
import com.stripe.model.Event;

import com.stripe.net.Webhook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import payments.stripe.handler.StripeWebHockHandler;

@RestController
@RequestMapping("/api/payment/stripe/webhock")
public class StripeWebHockController {

    private final StripeWebHockHandler stripeWebHockHandler;

    private final String endpointSecret;

    public StripeWebHockController(StripeWebHockHandler stripeWebHockHandler, @Value("${stripe.webhook.secret}") String endpointSecret) {
        this.stripeWebHockHandler = stripeWebHockHandler;
        this.endpointSecret = endpointSecret;
    }


    @PostMapping
    public ResponseEntity<Void> capturePayments(@RequestBody String payload, @RequestHeader("Stripe-Signature") String sigHeader) {
        try {

            Event event = Webhook.constructEvent(payload, sigHeader, endpointSecret);

            stripeWebHockHandler.capturePayment(event);

            return ResponseEntity.noContent().build();
        } catch (SignatureVerificationException e) {
            throw new RuntimeException("Invalid webhook signature", e);
        }
    }


}
