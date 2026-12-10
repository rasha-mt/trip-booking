package payments.stripe.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import payments.stripe.entity.StripePayment;

import java.util.Optional;

public interface StripePaymentRepository extends JpaRepository<StripePayment,Long> {
    Optional<StripePayment> findBySessionId(String sessionId);

}
