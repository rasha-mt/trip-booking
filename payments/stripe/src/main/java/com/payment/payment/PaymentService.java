package com.payment.payment;

import com.payment.dto.PaymentRequest;
import com.payment.dto.PaymentResponse;
import com.payment.dto.PaymentResult;
import com.payment.entity.Payment;
import com.payment.entity.StripePayment;
import com.payment.enums.PaymentMethod;
import com.payment.enums.PaymentStatus;
import com.payment.repository.PaymentRepository;
import com.payment.repository.StripePaymentRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import jakarta.transaction.Transactional;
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
