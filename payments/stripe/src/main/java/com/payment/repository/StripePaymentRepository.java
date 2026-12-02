package com.payment.repository;

import com.payment.entity.StripePayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StripePaymentRepository extends JpaRepository<StripePayment,Long> {
    Optional<StripePayment> findBySessionId(String sessionId);

}
