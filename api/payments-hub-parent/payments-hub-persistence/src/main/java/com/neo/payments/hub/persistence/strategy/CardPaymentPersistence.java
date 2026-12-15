package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.CardPayment;
import com.neo.payments.hub.model.payment.PaymentRecord;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CardPaymentPersistence
        implements PaymentPersistence<CardPayment> {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.CARD.equals(paymentMethod);
    }

    @Override
    public Class<CardPayment> getPaymentType() {
        return CardPayment.class;
    }

    @Override
    public void save(CardPayment payment) {

        String sql = """
                INSERT INTO CARD_PAYMENT (
                    PAYMENT_ID,
                    CARD_TOKEN,
                    MERCHANT_ID,
                    AUTHORIZATION_REFERENCE
                )
                VALUES (?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getCardToken(),
                payment.getMerchantId(),
                payment.getAuthorizationReference()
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