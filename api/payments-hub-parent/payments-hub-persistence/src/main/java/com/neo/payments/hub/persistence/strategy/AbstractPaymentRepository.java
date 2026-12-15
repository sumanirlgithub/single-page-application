package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.model.payment.Payment;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * Both implementations (DirectDebit and Card) may share JDBC functionality, such as:
 * - Executing SQL using JdbcTemplate.
 * - Handling common database operations.
 * - Mapping common database values.
 * - Reusing shared helper methods.
 * - executeUpdate()
 * - Common query helpers
 * - Common row-mapping functionality
 * - Shared database exception handling
 * This is where an AbstractPaymentPersistence<T> can be useful.
 * @param <T>
 */
public abstract class AbstractPaymentRepository<T extends Payment> implements PaymentDetailsRepository<T> {

    protected final JdbcTemplate jdbcTemplate;

    protected AbstractPaymentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    protected void executeUpdate(String sql, Object... parameters) {
        jdbcTemplate.update(sql, parameters);
    }
}