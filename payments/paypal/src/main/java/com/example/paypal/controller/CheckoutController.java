package com.example.paypal.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.paypal.dto.CaptureResponseDTO;
import com.example.paypal.dto.OrderDTO;
import com.example.paypal.dto.OrderResponseDTO;
import com.example.paypal.service.CheckoutService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping(value = "/checkout")
@RequiredArgsConstructor
@Slf4j
public class CheckoutController {

    private final CheckoutService checkoutService;

    @PostMapping("/authorize")
    public ResponseEntity<OrderResponseDTO> createAuthorizationOrder(@RequestBody OrderDTO orderDTO) throws Exception {
        var orderResponse = checkoutService.createAuthorizationOrder(orderDTO);
        return ResponseEntity.ok(orderResponse);
    }

    @GetMapping("/success")
    public ResponseEntity<String> paymentSuccess(@RequestParam("token") String token) throws Exception {
        var authTransaction = checkoutService.authorizeOrder(token);
        return ResponseEntity.ok("Payment authorized (authorizationId: " + authTransaction.getPaypalAuthorizationId() + ")");
    }

    @PostMapping("/{paypalOrderId}/capture")
    public ResponseEntity<CaptureResponseDTO> captureOrder(@PathVariable String paypalOrderId) throws Exception {
        var captureResponse = checkoutService.captureOrder(paypalOrderId);
        return ResponseEntity.ok(captureResponse);
    }

}