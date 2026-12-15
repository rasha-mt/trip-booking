package com.mentorship.notification_service.repository;

import com.mentorship.notification_service.model.CustomerInfo;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class CustomerRepository {
    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    public CustomerRepository(NamedParameterJdbcTemplate namedParameterJdbcTemplate){
        this.namedParameterJdbcTemplate=  namedParameterJdbcTemplate;
    }
    public Map<String, CustomerInfo> findByUserIds(Collection<String> userIds) {

        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }

        String sql = """
                SELECT user_id, email, phone_number,name
                FROM customer
                WHERE user_id IN (:userIds)
                """;

        var params = new MapSqlParameterSource()
                .addValue("userIds", userIds);

        List<CustomerInfo> customers =
                namedParameterJdbcTemplate.query(
                        sql,
                        params,
                        (rs, rowNum) -> new CustomerInfo(
                                rs.getString("user_id"),
                                rs.getString("email"),
                                rs.getString("phone_number"),
                                rs.getString("name")
                        )
                );

        return customers.stream()
                .collect(Collectors.toMap(
                        CustomerInfo::userId,
                        Function.identity()
                ));
    }
}
