package com.example.paypal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.paypal.client.PayPalHttpClient;
import com.example.paypal.dto.AuthorizeOrderResponseDTO;
import com.example.paypal.dto.CaptureResponseDTO;
import com.example.paypal.dto.MoneyDTO;
import com.example.paypal.dto.OrderDTO;
import com.example.paypal.dto.OrderIntent;
import com.example.paypal.dto.OrderResponseDTO;
import com.example.paypal.dto.OrderStatus;
import com.example.paypal.dto.PurchaseUnit;
import com.example.paypal.dto.TransactionType;
import com.example.paypal.entity.Order;
import com.example.paypal.entity.Transaction;
import com.example.paypal.repository.OrderRepository;
import com.example.paypal.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock
    private PayPalHttpClient payPalHttpClient;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @InjectMocks
    private CheckoutService checkoutService;

    private Order sampleOrder;

    @BeforeEach
    void setUp() {
        sampleOrder = new Order();
        sampleOrder.setId(1L);
        sampleOrder.setPaypalOrderId("ORDER-123");
        sampleOrder.setIntent(OrderIntent.AUTHORIZE.name());
        sampleOrder.setPaypalOrderStatus(OrderStatus.CREATED.name());
        sampleOrder.setTotalAmount(new BigDecimal("150.00"));
        sampleOrder.setCurrency("USD");
        sampleOrder.setBookingReference("HOTEL-302");
    }

    @Test
    void createAuthorizationOrder_forcesAuthorizeIntentAndPersistsOrder() throws Exception {
        var unit = new PurchaseUnit();
        unit.setDescription("Hotel Room - 3 Nights");
        unit.setAmount(MoneyDTO.builder().currencyCode("USD").value("150.00").build());

        var orderDTO = new OrderDTO();
        orderDTO.setIntent(OrderIntent.CAPTURE); // should be overridden to AUTHORIZE
        orderDTO.setBookingReference("HOTEL-302");
        orderDTO.setPurchaseUnits(List.of(unit));

        var paypalResponse = new OrderResponseDTO();
        paypalResponse.setId("ORDER-123");
        paypalResponse.setStatus(OrderStatus.CREATED);

        when(payPalHttpClient.createOrder(any(OrderDTO.class))).thenReturn(paypalResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = checkoutService.createAuthorizationOrder(orderDTO);

        assertEquals("ORDER-123", result.getId());
        assertEquals(OrderIntent.AUTHORIZE, orderDTO.getIntent());
        assertEquals("HOTEL-302", orderDTO.getPurchaseUnits().get(0).getCustomId());

        var orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        var saved = orderCaptor.getValue();
        assertEquals("ORDER-123", saved.getPaypalOrderId());
        assertEquals("AUTHORIZE", saved.getIntent());
        assertEquals("CREATED", saved.getPaypalOrderStatus());
        assertEquals(new BigDecimal("150.00"), saved.getTotalAmount());
        assertEquals("USD", saved.getCurrency());
    }

    @Test
    void authorizeOrder_callsPayPalAndSavesAuthorizationTransaction() throws Exception {
        var authDto = new AuthorizeOrderResponseDTO.AuthorizationDTO();
        authDto.setId("AUTH-999");
        authDto.setStatus("CREATED");
        authDto.setAmount(MoneyDTO.builder().currencyCode("USD").value("150.00").build());
        authDto.setExpirationTime("2026-12-24T03:00:00Z");

        var payments = new AuthorizeOrderResponseDTO.PaymentsDTO();
        payments.setAuthorizations(List.of(authDto));

        var unitPayments = new AuthorizeOrderResponseDTO.PurchaseUnitPaymentsDTO();
        unitPayments.setPayments(payments);

        var authResponse = new AuthorizeOrderResponseDTO();
        authResponse.setId("ORDER-123");
        authResponse.setStatus("COMPLETED");
        authResponse.setPurchaseUnits(List.of(unitPayments));

        when(orderRepository.findByPaypalOrderId("ORDER-123")).thenReturn(Optional.of(sampleOrder));
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.AUTHORIZATION.name()))
                .thenReturn(Optional.empty());
        when(payPalHttpClient.authorizeOrder("ORDER-123")).thenReturn(authResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var savedTx = checkoutService.authorizeOrder("ORDER-123");

        assertEquals(OrderStatus.AUTHORIZED.name(), sampleOrder.getPaypalOrderStatus());
        assertEquals(TransactionType.AUTHORIZATION.name(), savedTx.getTransactionType());
        assertEquals("AUTH-999", savedTx.getPaypalAuthorizationId());
        assertEquals("CREATED", savedTx.getStatus());
        assertEquals(LocalDateTime.of(2026, 12, 24, 3, 0, 0), savedTx.getExpiresAt());
    }

    @Test
    void authorizeOrder_isIdempotentWhenAlreadyAuthorized() throws Exception {
        var existingTx = new Transaction();
        existingTx.setId(10L);
        existingTx.setTransactionType(TransactionType.AUTHORIZATION.name());
        existingTx.setPaypalAuthorizationId("AUTH-999");

        when(orderRepository.findByPaypalOrderId("ORDER-123")).thenReturn(Optional.of(sampleOrder));
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.AUTHORIZATION.name()))
                .thenReturn(Optional.of(existingTx));

        var result = checkoutService.authorizeOrder("ORDER-123");

        assertEquals("AUTH-999", result.getPaypalAuthorizationId());
        verify(payPalHttpClient, never()).authorizeOrder(any());
    }

    @Test
    void captureOrder_capturesAuthorizationAndSavesCaptureTransaction() throws Exception {
        var authTx = new Transaction();
        authTx.setId(10L);
        authTx.setOrder(sampleOrder);
        authTx.setTransactionType(TransactionType.AUTHORIZATION.name());
        authTx.setPaypalAuthorizationId("AUTH-999");

        var captureResponse = new CaptureResponseDTO();
        captureResponse.setId("CAP-777");
        captureResponse.setStatus("COMPLETED");
        captureResponse.setFinalCapture(true);
        captureResponse.setAmount(MoneyDTO.builder().currencyCode("USD").value("150.00").build());

        when(orderRepository.findByPaypalOrderId("ORDER-123")).thenReturn(Optional.of(sampleOrder));
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.CAPTURE.name()))
                .thenReturn(Optional.empty());
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.AUTHORIZATION.name()))
                .thenReturn(Optional.of(authTx));
        when(payPalHttpClient.captureAuthorization("AUTH-999")).thenReturn(captureResponse);
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = checkoutService.captureOrder("ORDER-123");

        assertEquals("CAP-777", result.getId());
        assertEquals("COMPLETED", result.getStatus());
        assertEquals(OrderStatus.COMPLETED.name(), sampleOrder.getPaypalOrderStatus());

        var txCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(txCaptor.capture());
        var savedCapture = txCaptor.getValue();
        assertEquals(TransactionType.CAPTURE.name(), savedCapture.getTransactionType());
        assertEquals("AUTH-999", savedCapture.getPaypalAuthorizationId());
        assertEquals("CAP-777", savedCapture.getPaypalCaptureId());
        assertEquals(new BigDecimal("150.00"), savedCapture.getAmount());
    }

    @Test
    void captureOrder_isIdempotentWhenAlreadyCaptured() throws Exception {
        var existingCapture = new Transaction();
        existingCapture.setId(20L);
        existingCapture.setTransactionType(TransactionType.CAPTURE.name());
        existingCapture.setPaypalCaptureId("CAP-777");
        existingCapture.setStatus("COMPLETED");
        existingCapture.setAmount(new BigDecimal("150.00"));
        existingCapture.setCurrency("USD");

        when(orderRepository.findByPaypalOrderId("ORDER-123")).thenReturn(Optional.of(sampleOrder));
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.CAPTURE.name()))
                .thenReturn(Optional.of(existingCapture));

        var result = checkoutService.captureOrder("ORDER-123");

        assertNotNull(result);
        assertEquals("CAP-777", result.getId());
        assertEquals("COMPLETED", result.getStatus());
        verify(payPalHttpClient, never()).captureAuthorization(any());
    }

    @Test
    void captureOrder_throwsWhenOrderNotAuthorizedYet() {
        when(orderRepository.findByPaypalOrderId("ORDER-123")).thenReturn(Optional.of(sampleOrder));
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.CAPTURE.name()))
                .thenReturn(Optional.empty());
        when(transactionRepository.findFirstByOrderIdAndTransactionType(1L, TransactionType.AUTHORIZATION.name()))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> checkoutService.captureOrder("ORDER-123"));
    }
}
