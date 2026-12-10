package payments.stripe.payment;


import payments.stripe.dto.PaymentRequest;
import payments.stripe.dto.PaymentResult;
import payments.stripe.entity.Payment;

public interface PaymentProvider {
    PaymentResult createPayment(PaymentRequest request, Payment payment);

}
