package com.payment.payment.provider;

import com.payment.dto.PaymentConfirm;
import com.payment.dto.PaymentRequest;
import com.payment.dto.PaymentResult;
import com.payment.entity.Payment;
import com.payment.entity.StripePayment;
import com.payment.enums.PaymentStatus;
import com.payment.payment.PaymentProvider;
import com.payment.repository.StripePaymentRepository;
import com.stripe.exception.EventDataObjectDeserializationException;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.Event;
import com.stripe.model.checkout.Session;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.checkout.SessionCreateParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Slf4j
@Component("STRIPE")
public class StripePaymentProvider implements PaymentProvider {

    @Value("${successUrl}")
    private String successUrl;
    @Value("${failureUrl}")
    private String failureUrl;
    private final StripePaymentRepository stripePaymentRepository;


    public StripePaymentProvider(StripePaymentRepository stripePaymentRepository){
        this.stripePaymentRepository = stripePaymentRepository;

    }


    @Override
    public PaymentResult createPayment(PaymentRequest paymentRequest, Payment payment){
        log.info("Start creating payment for booking id:{},withPayment id:{}",paymentRequest.BookingId(),payment.getPaymentId());

        try {
            CustomerCreateParams customerParams = CustomerCreateParams.builder()
                    .setName(paymentRequest.customerName())
                    .setEmail(paymentRequest.customerEmail())
                    .build();
            Customer customer = Customer.create(customerParams);

            SessionCreateParams.LineItem.PriceData.ProductData productData = SessionCreateParams.LineItem.PriceData.ProductData.builder()
                    .setName(paymentRequest.BookingName())
                    .setDescription("Booking ID: " + paymentRequest.BookingId())
                    .build();


            SessionCreateParams.LineItem.PriceData priceData = SessionCreateParams.LineItem.PriceData.builder()
                    .setCurrency(paymentRequest.currency())
                    .setUnitAmountDecimal(paymentRequest.amount())
                    .setProductData(productData)
                    .build();

            SessionCreateParams.LineItem lineItem = SessionCreateParams.LineItem.builder()
                    .setQuantity(1L)
                    .setPriceData(priceData)
                    .build();

            SessionCreateParams sessionParams = SessionCreateParams.builder()
                    .setMode(SessionCreateParams.Mode.PAYMENT)
                    .setBillingAddressCollection(SessionCreateParams.BillingAddressCollection.REQUIRED)
                    .setCustomer(customer.getId())
                    .setSuccessUrl(successUrl)
                    .setCancelUrl(failureUrl)
                    .putMetadata("userId",paymentRequest.customerId().toString())
                    .putMetadata("bookingId",paymentRequest.BookingId().toString())
                    .addLineItem(lineItem)
                    .build();

            Session session = Session.create(sessionParams);
            log.info("Creat Successfully stripe session with sessionId:{}",session.getId());

            StripePayment stripePayment = StripePayment.buildStripePayment(session.getId(),payment);
            stripePaymentRepository.save(stripePayment);
            log.info("saving session details in stipe-payment-id:{}",stripePayment.getId());

            return new PaymentResult(session.getUrl(),session.getId());
        } catch (StripeException e) {
            log.error("error with creating session for booking with id:{}",paymentRequest.BookingId());
            throw new RuntimeException("Failed to create Stripe session", e);
        }
    }




}


