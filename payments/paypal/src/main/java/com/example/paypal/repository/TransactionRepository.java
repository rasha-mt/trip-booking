package com.example.paypal.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.paypal.entity.Transaction;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByOrderId(Long orderId);

    Optional<Transaction> findByPaypalCaptureId(String paypalCaptureId);

    Optional<Transaction> findByPaypalAuthorizationId(String paypalAuthorizationId);

    Optional<Transaction> findFirstByOrderIdAndTransactionType(Long orderId, String transactionType);
}
