package com.mentorship.notification_service.repository;

import com.mentorship.notification_service.model.CustomerInfo;
import com.mentorship.notification_service.model.NotificationEvent;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class NotificationRepository {

    private final JdbcTemplate jdbcTemplate;
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public NotificationRepository(
            JdbcTemplate jdbcTemplate,
            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
    }

    public void saveBatch(List<NotificationEvent> events) {

        if (events == null || events.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO notification_request
                    (transaction_id, user_id, flight_id, payment_status)
                VALUES (?, ?, ?, 'PENDING')
                ON CONFLICT (transaction_id) DO NOTHING
                """;

        jdbcTemplate.batchUpdate(
                sql,
                events,
                events.size(),
                (ps, event) -> {
                    ps.setString(1, event.getTransactionId());
                    ps.setString(2, event.getUserId());
                    ps.setString(3, event.getFlightId());
                }
        );
    }


}
