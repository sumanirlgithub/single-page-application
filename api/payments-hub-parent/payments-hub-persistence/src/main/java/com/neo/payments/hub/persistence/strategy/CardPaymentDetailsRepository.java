
package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.CardPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CardPaymentDetailsRepository
        extends AbstractPaymentRepository {

    public CardPaymentDetailsRepository(JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.CARD.equals(paymentMethod);
    }

    @Override
    public void save(Payment payment) {

        if (!(payment instanceof CardPayment cardPayment)) {
            throw new IllegalArgumentException(
                    "CardPaymentDetailsRepository only supports CardPayment"
            );
        }

        String sql = """
                INSERT INTO CARD_PAYMENT (
                    PAYMENT_ID,
                    CARD_TOKEN,
                    MERCHANT_ID,
                    AUTHORIZATION_REFERENCE
                )
                VALUES (?, ?, ?, ?)
                """;

        executeUpdate(
                sql,
                cardPayment.getPaymentId(),
                cardPayment.getCardToken(),
                cardPayment.getMerchantId(),
                cardPayment.getAuthorizationReference()
        );
    }

    @Override
    public CardPayment findPaymentDetails(PaymentRecord record) {

        String sql = """
                SELECT
                    CARD_TOKEN,
                    MERCHANT_ID,
                    AUTHORIZATION_REFERENCE
                FROM CARD_PAYMENT
                WHERE PAYMENT_ID = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new CardPayment(
                        record.paymentId(),
                        record.submissionId(),
                        record.amountRemit(),
                        record.currency(),
                        record.idInternal(),
                        record.paymentAction(),
                        record.paymentStatus(),
                        record.originatingSystemReference(),
                        record.requestedCollectionDate(),
                        record.lodgementDate(),
                        record.rejectedDate(),
                        record.creditedDate(),
                        record.createdAt(),
                        record.updatedAt(),
                        rs.getString("CARD_TOKEN"),
                        rs.getString("MERCHANT_ID"),
                        rs.getString("AUTHORIZATION_REFERENCE")
                ),
                record.paymentId()
        );
    }
}
