package com.mentorship.notification_service.repository;

import com.mentorship.notification_service.model.PaymentStatusEvent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class PaymentStatusRepository {

    private final JdbcTemplate jdbcTemplate;

    public PaymentStatusRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void saveBatch(List<PaymentStatusEvent> events) {

        String sql = """
            INSERT INTO payment_status
                (transaction_id, payment_status,notification_status created_at)
            VALUES (?, ?,'n', CURRENT_TIMESTAMP)
            ON CONFLICT (transaction_id) DO NOTHING
            """;

        jdbcTemplate.batchUpdate(
                sql,
                events,
                events.size(),
                (ps, event) -> {
                    ps.setString(1, event.getTransactionId());
                    ps.setString(2, event.getStatus());
                }
        );
    }

    public void updateBatch(List<String> transactionIds) {

        String sql = """
                        UPDATE payment_status
                        SET notification_status = 'y'
                        WHERE transaction_id = ?
                    """;

        jdbcTemplate.batchUpdate(
                sql,
                transactionIds,
                transactionIds.size(),
                (ps, transactionId) -> {
                    ps.setString(1, transactionId);
                }
        );
    }
}
