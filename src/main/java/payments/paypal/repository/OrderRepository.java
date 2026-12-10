package payments.paypal.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import payments.paypal.entity.Order;

import java.util.Optional;

/**
 * Repository interface for Order entity.
 * Provides methods to interact with the orders table in the database.
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * Find an order by the PayPal order ID.
     * Since each PayPal order ID is unique, we return an Optional.
     */
    Optional<Order> findByPaypalOrderId(String paypalOrderId);
}

