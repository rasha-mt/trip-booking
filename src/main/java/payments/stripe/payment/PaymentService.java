package payments.stripe.payment;

import payments.stripe.dto.PaymentRequest;
import payments.stripe.dto.PaymentResponse;
import payments.stripe.dto.PaymentResult;
import payments.stripe.entity.Payment;
import payments.stripe.enums.PaymentMethod;
import payments.stripe.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Map;
@Slf4j
@RequiredArgsConstructor
@Service
public class PaymentService {


    private final Map<String, PaymentProvider> paymentProviders;
    private final PaymentRepository paymentRepository;

    public PaymentResponse pay(PaymentRequest request, PaymentMethod paymentMethod){

        Payment payment= Payment.buildPayment(request,paymentMethod);

        log.info("building new payment:{}",payment.getPaymentId());

        paymentRepository.save(payment);

        log.info("saving  payment:{} to database",payment.getPaymentId());

        PaymentResult result =  paymentProviders.get(paymentMethod.toString()).createPayment(request,payment);
        return new PaymentResponse(payment.getPaymentId(),result,payment.getPaymentStatus());
    }




}
