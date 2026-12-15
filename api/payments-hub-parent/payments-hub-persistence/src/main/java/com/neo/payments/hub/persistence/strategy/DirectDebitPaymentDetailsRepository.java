package com.neo.payments.hub.persistence.strategy;


import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.SequenceType;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.persistence.strategy.AbstractPaymentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
@Slf4j
public class DirectDebitPaymentDetailsRepository extends AbstractPaymentRepository<DirectDebitPayment> {

    public DirectDebitPaymentDetailsRepository(JdbcTemplate jdbcTemplate) {
        super(jdbcTemplate);
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.DIRECT_DEBIT.equals(paymentMethod);
    }

    @Override
    public Class<DirectDebitPayment> getPaymentType() {
        return DirectDebitPayment.class;
    }

    @Override
    public void save(DirectDebitPayment payment) {

        log.info(
                "Saving direct debit payment details. paymentId={}",
                payment.getPaymentId()
        );

        String sql = """
                INSERT INTO DIRECT_DEBIT_PAYMENT (
                    PAYMENT_ID,
                    DEBTOR_NAME,
                    DEBTOR_IBAN,
                    DEBTOR_BIC,
                    CREDITOR_NAME,
                    CREDITOR_ID,
                    CREDITOR_IBAN,
                    CREDITOR_BIC,
                    ID_UMR,
                    SEQUENCE_TYPE
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?,  ?)
                """;

        executeUpdate(
                sql,
                payment.getPaymentId(),
                payment.getDebtorName(),
                payment.getDebtorIban(),
                payment.getDebtorBic(),
                payment.getCreditorName(),
                payment.getCreditorId(),
                payment.getCreditorIban(),
                payment.getCreditorBic(),
                payment.getIdUmr(),
                payment.getSequenceType().name()
        );
    }

    @Override
    public DirectDebitPayment findPaymentDetails(PaymentRecord record) {

        String sql = """
                SELECT
                    DEBTOR_NAME,
                    DEBTOR_IBAN,
                    DEBTOR_BIC,
                    CREDITOR_NAME,
                    CREDITOR_ID,
                    CREDITOR_IBAN,
                    CREDITOR_BIC,
                    ID_UMR,
                    SEQUENCE_TYPE
                FROM DIRECT_DEBIT_PAYMENT
                WHERE PAYMENT_ID = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> new DirectDebitPayment(
                        record.paymentId(),
                        record.submissionId(),
                        record.amountRemit(),
                        record.currency(),
                        record.idInternal(),
                        record.paymentAction(),
                        record.paymentStatus(),
                        record.originatingSystemReference(),
                        record.requestedCollectionDate(),
                        record.rejectedDate(),
                        record.lodgementDate(),
                        record.creditedDate(),
                        record.createdAt(),
                        record.updatedAt(),

                        rs.getString("DEBTOR_NAME"),
                        rs.getString("DEBTOR_IBAN"),
                        rs.getString("DEBTOR_BIC"),

                        rs.getString("CREDITOR_NAME"),
                        rs.getString("CREDITOR_ID"),
                        rs.getString("CREDITOR_IBAN"),
                        rs.getString("CREDITOR_BIC"),


                        rs.getString("ID_UMR"),


                        SequenceType.valueOf(rs.getString("SEQUENCE_TYPE"))
                ),
                record.paymentId()
        );
    }

}