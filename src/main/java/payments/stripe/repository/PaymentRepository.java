package payments.stripe.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import payments.stripe.entity.Payment;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment,Long> {
    Optional<Payment> findByBookingId(Long bookingId);
}
