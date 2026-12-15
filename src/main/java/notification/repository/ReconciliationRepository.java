package com.mentorship.notification_service.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ReconciliationRepository {

   private final NamedParameterJdbcTemplate jdbcTemplate;

   public ReconciliationRepository(NamedParameterJdbcTemplate jdbcTemplate) {
      this.jdbcTemplate = jdbcTemplate;
   }

   private static final String FIND_SUCCESSFUL_TRANSACTION_IDS = """
            SELECT DISTINCT nr.transaction_id
            FROM notification_request nr
            JOIN payment_status ps
              ON nr.transaction_id = ps.transaction_id
            WHERE ps.status = :status
                  AND ps.notification_status = 'n'
            """;

   public List<String> findSuccessfulTransactionIds() {
      return jdbcTemplate.queryForList(
              FIND_SUCCESSFUL_TRANSACTION_IDS,
              new MapSqlParameterSource("status", "SUCCESS"),
              String.class);
   }
}