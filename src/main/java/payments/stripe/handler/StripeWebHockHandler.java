package payments.stripe.handler;

import payments.stripe.entity.Payment;
import payments.stripe.enums.PaymentStatus;
import payments.stripe.repository.PaymentRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
@Slf4j
@RequiredArgsConstructor
@Component
public class StripeWebHockHandler {

    private final PaymentRepository paymentRepository;

    public void capturePayment(Event event) {
        if ("checkout.session.completed".equals(event.getType())) {
            Session session;
            try {
                session = (Session) event.getDataObjectDeserializer().deserializeUnsafe();
            } catch (EventDataObjectDeserializationException e) {
                throw new RuntimeException(e);
            }

            Long bookingId = Long.parseLong(session.getMetadata().get("bookingId"));
            Payment payment = paymentRepository.findByBookingId(bookingId).orElseThrow();

            payment.setPaymentStatus(PaymentStatus.SUCCEEDED);

            log.info("Successfully confirmed the booking for Booking Id: {}",payment.getPaymentId());
        } else {
            log.info("Unhandled event type: {}",event.getType());
        }
    }
}
