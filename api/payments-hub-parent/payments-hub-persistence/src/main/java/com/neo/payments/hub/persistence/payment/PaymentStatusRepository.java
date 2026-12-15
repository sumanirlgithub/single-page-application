package com.neo.payments.hub.persistence.payment;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PaymentStatusRepository {

    private final JdbcTemplate jdbcTemplate;

    public Optional<PaymentStatus> findStatusByPaymentId(String paymentId) {

        String sql = """
                SELECT PAYMENT_STATUS
                FROM PAYMENT
                WHERE PAYMENT_ID = ?
                """;

        try {
            PaymentStatus status = jdbcTemplate.queryForObject(
                    sql,
                    (rs, rowNum) -> PaymentStatus.valueOf(
                            rs.getString("PAYMENT_STATUS")
                    ),
                    paymentId
            );

            return Optional.ofNullable(status);

        } catch (EmptyResultDataAccessException exception) {
            return Optional.empty();
        }
    }

    public int updateStatus(
            String paymentId,
            PaymentStatus expectedStatus,
            PaymentStatus newStatus) {

        String sql = """
                UPDATE PAYMENT
                SET PAYMENT_STATUS = ?,
                    UPDATED_AT = CURRENT_TIMESTAMP
                WHERE PAYMENT_ID = ?
                  AND PAYMENT_STATUS = ?
                """;

        return jdbcTemplate.update(
                sql,
                newStatus.name(),
                paymentId,
                expectedStatus.name()
        );
    }

}