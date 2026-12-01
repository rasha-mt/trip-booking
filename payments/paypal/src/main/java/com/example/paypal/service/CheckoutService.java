package com.example.paypal.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.paypal.client.PayPalHttpClient;
import com.example.paypal.dto.AuthorizeOrderResponseDTO;
import com.example.paypal.dto.CaptureResponseDTO;
import com.example.paypal.dto.MoneyDTO;
import com.example.paypal.dto.OrderDTO;
import com.example.paypal.dto.OrderIntent;
import com.example.paypal.dto.OrderResponseDTO;
import com.example.paypal.dto.OrderStatus;
import com.example.paypal.dto.PayPalAppContextDTO;
import com.example.paypal.dto.PaymentLandingPage;
import com.example.paypal.dto.TransactionType;
import com.example.paypal.entity.Order;
import com.example.paypal.entity.Transaction;
import com.example.paypal.repository.OrderRepository;
import com.example.paypal.repository.TransactionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutService {

    private final PayPalHttpClient payPalHttpClient;
    private final OrderRepository orderRepository;
    private final TransactionRepository transactionRepository;

    @Transactional
    public OrderResponseDTO createAuthorizationOrder(OrderDTO orderDTO) throws Exception {
        orderDTO.setIntent(OrderIntent.AUTHORIZE);

        var bookingRef = (orderDTO.getBookingReference() != null && !orderDTO.getBookingReference().isBlank())
                ? orderDTO.getBookingReference()
                : "BK-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        var appContext = new PayPalAppContextDTO();
        appContext.setReturnUrl("http://localhost:8080/checkout/success");
        appContext.setBrandName("My brand");
        appContext.setLandingPage(PaymentLandingPage.NO_PREFERENCE);
        orderDTO.setApplicationContext(appContext);

        BigDecimal totalAmount = null;
        String currency = null;
        if (orderDTO.getPurchaseUnits() != null && !orderDTO.getPurchaseUnits().isEmpty()) {
            var purchaseUnit = orderDTO.getPurchaseUnits().get(0);
            if (purchaseUnit.getCustomId() == null || purchaseUnit.getCustomId().isBlank()) {
                purchaseUnit.setCustomId(bookingRef);
            }
            if (purchaseUnit.getAmount() != null) {
                var amountDto = purchaseUnit.getAmount();
                if (amountDto.getValue() != null && !amountDto.getValue().isBlank()) {
                    totalAmount = new BigDecimal(amountDto.getValue());
                }
                currency = amountDto.getCurrencyCode();
            }
        }

        var orderResponse = payPalHttpClient.createOrder(orderDTO);

        var entity = new Order();
        entity.setPaypalOrderId(orderResponse.getId());
        entity.setIntent(OrderIntent.AUTHORIZE.name());
        entity.setPaypalOrderStatus(orderResponse.getStatus().name());
        entity.setBookingReference(bookingRef);
        entity.setTotalAmount(totalAmount);
        entity.setCurrency(currency);
        entity.setCreatedAt(LocalDateTime.now());

        var out = orderRepository.save(entity);
        log.info("Saved authorization order: {}", out);

        return orderResponse;
    }

    @Transactional
    public Transaction authorizeOrder(String paypalOrderId) throws Exception {
        var order = orderRepository.findByPaypalOrderId(paypalOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + paypalOrderId));

        var existingAuth = transactionRepository.findFirstByOrderIdAndTransactionType(
                order.getId(), TransactionType.AUTHORIZATION.name());
        if (existingAuth.isPresent()) {
            log.info("Order {} already authorized with authorizationId: {}",
                    paypalOrderId, existingAuth.get().getPaypalAuthorizationId());
            return existingAuth.get();
        }

        var authResponse = payPalHttpClient.authorizeOrder(paypalOrderId);
        var authorization = extractAuthorization(authResponse, paypalOrderId);

        order.setPaypalOrderStatus(OrderStatus.AUTHORIZED.name());
        var savedOrder = orderRepository.save(order);
        log.info("Updated order status to AUTHORIZED for orderId: {}", savedOrder.getId());

        var transaction = new Transaction();
        transaction.setOrder(savedOrder);
        transaction.setTransactionType(TransactionType.AUTHORIZATION.name());
        transaction.setPaypalAuthorizationId(authorization.getId());
        transaction.setAmount(authorization.getAmount() != null && authorization.getAmount().getValue() != null
                ? new BigDecimal(authorization.getAmount().getValue())
                : savedOrder.getTotalAmount());
        transaction.setCurrency(authorization.getAmount() != null && authorization.getAmount().getCurrencyCode() != null
                ? authorization.getAmount().getCurrencyCode()
                : savedOrder.getCurrency());
        transaction.setStatus(authorization.getStatus() != null ? authorization.getStatus() : "CREATED");
        transaction.setPaymentMethod("PAYPAL");
        transaction.setExpiresAt(parseIsoTimestamp(authorization.getExpirationTime()));
        transaction.setCreatedAt(LocalDateTime.now());

        var savedTransaction = transactionRepository.save(transaction);
        log.info("Saved AUTHORIZATION transaction {} (paypalAuthorizationId={}) for orderId: {}",
                savedTransaction.getId(), savedTransaction.getPaypalAuthorizationId(), savedOrder.getId());

        return savedTransaction;
    }

    @Transactional
    public CaptureResponseDTO captureOrder(String paypalOrderId) throws Exception {
        var order = orderRepository.findByPaypalOrderId(paypalOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + paypalOrderId));

        var existingCapture = transactionRepository.findFirstByOrderIdAndTransactionType(
                order.getId(), TransactionType.CAPTURE.name());
        if (existingCapture.isPresent()) {
            var tx = existingCapture.get();
            log.info("Order {} already captured with captureId: {}", paypalOrderId, tx.getPaypalCaptureId());
            var cachedResponse = new CaptureResponseDTO();
            cachedResponse.setId(tx.getPaypalCaptureId());
            cachedResponse.setStatus(tx.getStatus());
            cachedResponse.setFinalCapture(true);
            if (tx.getAmount() != null) {
                cachedResponse.setAmount(MoneyDTO.builder()
                        .currencyCode(tx.getCurrency())
                        .value(tx.getAmount().toPlainString())
                        .build());
            }
            return cachedResponse;
        }

        var authTransaction = transactionRepository.findFirstByOrderIdAndTransactionType(
                order.getId(), TransactionType.AUTHORIZATION.name())
                .orElseThrow(() -> new IllegalStateException(
                        "Order has not been authorized yet: " + paypalOrderId));

        if (authTransaction.getPaypalAuthorizationId() == null || authTransaction.getPaypalAuthorizationId().isBlank()) {
            throw new IllegalStateException("Missing PayPal authorization ID for order: " + paypalOrderId);
        }

        var captureResponse = payPalHttpClient.captureAuthorization(authTransaction.getPaypalAuthorizationId());

        order.setPaypalOrderStatus(OrderStatus.COMPLETED.name());
        var savedOrder = orderRepository.save(order);
        log.info("Updated order status to COMPLETED for orderId: {}", savedOrder.getId());

        var captureTransaction = new Transaction();
        captureTransaction.setOrder(savedOrder);
        captureTransaction.setTransactionType(TransactionType.CAPTURE.name());
        captureTransaction.setPaypalAuthorizationId(authTransaction.getPaypalAuthorizationId());
        captureTransaction.setPaypalCaptureId(captureResponse.getId());
        captureTransaction.setAmount(captureResponse.getAmount() != null && captureResponse.getAmount().getValue() != null
                ? new BigDecimal(captureResponse.getAmount().getValue())
                : savedOrder.getTotalAmount());
        captureTransaction.setCurrency(captureResponse.getAmount() != null && captureResponse.getAmount().getCurrencyCode() != null
                ? captureResponse.getAmount().getCurrencyCode()
                : savedOrder.getCurrency());
        captureTransaction.setStatus(captureResponse.getStatus() != null ? captureResponse.getStatus() : "COMPLETED");
        captureTransaction.setPaymentMethod("PAYPAL");
        captureTransaction.setCreatedAt(LocalDateTime.now());

        var savedCapture = transactionRepository.save(captureTransaction);
        log.info("Saved CAPTURE transaction {} (paypalCaptureId={}) for orderId: {}",
                savedCapture.getId(), savedCapture.getPaypalCaptureId(), savedOrder.getId());

        return captureResponse;
    }

    private AuthorizeOrderResponseDTO.AuthorizationDTO extractAuthorization(
            AuthorizeOrderResponseDTO response, String paypalOrderId) {
        if (response == null || response.getPurchaseUnits() == null || response.getPurchaseUnits().isEmpty()) {
            throw new IllegalStateException("PayPal authorize response missing purchase_units for order: " + paypalOrderId);
        }
        var payments = response.getPurchaseUnits().get(0).getPayments();
        if (payments == null || payments.getAuthorizations() == null || payments.getAuthorizations().isEmpty()) {
            throw new IllegalStateException("PayPal authorize response missing authorizations for order: " + paypalOrderId);
        }
        return payments.getAuthorizations().get(0);
    }

    private LocalDateTime parseIsoTimestamp(String timestamp) {
        if (timestamp == null || timestamp.isBlank()) {
            return null;
        }
        return LocalDateTime.ofInstant(Instant.parse(timestamp), ZoneOffset.UTC);
    }
}
