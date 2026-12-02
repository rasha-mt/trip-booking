package com.payment.payment;

import com.payment.dto.PaymentRequest;
import com.payment.dto.PaymentResult;
import com.payment.entity.Payment;

public interface PaymentProvider {
    PaymentResult createPayment(PaymentRequest request, Payment payment);

}
