package com.neo.payments.hub.persistence.payment;

import com.neo.payments.hub.contract.payment.PaymentAction;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.contract.payment.SequenceType;
import com.neo.payments.hub.model.payment.CardPayment;
import com.neo.payments.hub.model.payment.DirectDebitPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Repository
@Slf4j
@RequiredArgsConstructor
public class PaymentRepository {

    private final JdbcTemplate jdbcTemplate;

    private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    private static final String FIND_BY_ORIGINATING_SYSTEM_REF_SQL = """
        SELECT
            PAYMENT_ID,
            SUBMISSION_ID,
            AMOUNT_REMIT,
            CURRENCY,
            DT_LODGMENT,
            ID_INTERNAL,
            PAYMENT_ACTION,
            PAYMENT_METHOD,
            PAYMENT_STATUS,
            TX_ORIGIN_SYSTEM_REF,
            CREATED_AT,
            UPDATED_AT
        FROM PAYMENT
        WHERE TX_ORIGIN_SYSTEM_REF = ?
        LIMIT 1
        """;


    public void storePayment(Payment payment) {

        String sql = """
            INSERT INTO PAYMENT (
                PAYMENT_ID,
                SUBMISSION_ID,
                AMOUNT_REMIT,
                CURRENCY,
                PAYMENT_ACTION,
                PAYMENT_METHOD,
                PAYMENT_STATUS,
                DT_REQ_COLLECTION,
                DT_LODGMENT,
                CREATED_AT,
                UPDATED_AT,
                ID_INTERNAL,
                TX_ORIGIN_SYSTEM_REF
            )
            VALUES (:idPayment, :idSubmission, :amountRemit, :currency, :paymentAction, :paymentMethod, :paymentStatus, :requestedCollectionDate, :lodgmentDate, :dateCreated, :dateUpdated,
            :idInternal, :originatingSystemRef)
            """;

        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("idPayment", payment.getPaymentId());
        paramMap.put("idSubmission", payment.getSubmissionId());
        paramMap.put("amountRemit", payment.getAmountRemit());
        paramMap.put("currency", payment.getCurrency());
        paramMap.put("paymentAction", payment.getPaymentAction() == null ? null : payment.getPaymentAction().name());
        paramMap.put("paymentMethod", payment.getPaymentMethod().name());
        paramMap.put("paymentStatus", payment.getPaymentStatus().name());
        paramMap.put("requestedCollectionDate", payment.getRequestedCollectionDate());
        paramMap.put("lodgmentDate", payment.getLodgmentDate());
        paramMap.put("dateCreated", Timestamp.from(payment.getCreatedAt()));
        paramMap.put("dateUpdated", Timestamp.from(payment.getUpdatedAt()));
        paramMap.put("idInternal", payment.getIdInternal());
        paramMap.put("originatingSystemRef", payment.getOriginatingSystemReference());

        log.info("PaymentRepository - storePayment - SQL: {}, paramMap: {}", sql, paramMap);
        namedParameterJdbcTemplate.update(sql, paramMap);

    }

    public void storePaymentV1(Payment payment) {

        String sql = """
            INSERT INTO PAYMENT (
                PAYMENT_ID,
                SUBMISSION_ID,
                AMOUNT_REMIT,
                CURRENCY,
                DT_LODGMENT,
                PAYMENT_ACTION,
                PAYMENT_METHOD,
                PAYMENT_STATUS,
                CREATED_AT,
                UPDATED_AT,
                ID_INTERNAL,
                TX_ORIGIN_SYSTEM_REF
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getSubmissionId(),
                payment.getAmountRemit(),
                payment.getCurrency(),
                payment.getPaymentAction() == null
                        ? null : payment.getPaymentAction().name(),
                payment.getPaymentMethod().name(),
                payment.getPaymentStatus().name(),
                Timestamp.from(payment.getCreatedAt()),       // 9 CREATED_AT
                Timestamp.from(payment.getUpdatedAt()),        // 10 UPDATED_AT
                payment.getIdInternal(),                      // 11 ID_INTERNAL
                payment.getOriginatingSystemReference()       // 12 TX_ORIGIN_SYSTEM_REF
        );

    }

    public Optional<PaymentRecord> findByOriginatingSystemReference(
            String originatingSystemReference) {

        if (originatingSystemReference == null
                || originatingSystemReference.isBlank()) {
            return Optional.empty();
        }

        return jdbcTemplate.query(
                FIND_BY_ORIGINATING_SYSTEM_REF_SQL,
                paymentRecordRowMapper(),
                originatingSystemReference
        ).stream().findFirst();
    }

    public Optional<PaymentRecord> findRecordByPaymentId(String paymentId) {

        String sql = """
                SELECT
                    PAYMENT_ID,
                    SUBMISSION_ID,
                    AMOUNT_REMIT,
                    CURRENCY,
                    DT_LODGMENT,
                    ID_INTERNAL,
                    PAYMENT_ACTION,
                    PAYMENT_METHOD,
                    PAYMENT_STATUS,
                    TX_ORIGIN_SYSTEM_REF,
                    CREATED_AT,
                    UPDATED_AT
                FROM PAYMENT
                WHERE PAYMENT_ID = ?
                """;

        return jdbcTemplate.query(
                sql,
                paymentRecordRowMapper(),
                paymentId
        ).stream().findFirst();
    }

    public int updateStatus(
            String paymentId,
            PaymentStatus currentStatus,
            PaymentStatus requestedStatus) {

        String sql = """
                UPDATE PAYMENT
                SET PAYMENT_STATUS = ?,
                    UPDATED_AT = CURRENT_TIMESTAMP
                WHERE PAYMENT_ID = ?
                  AND PAYMENT_STATUS = ?
                """;

        return jdbcTemplate.update(
                sql,
                requestedStatus.name(),
                paymentId,
                currentStatus.name()
        );
    }

    public int updatePaymentStatus(
            String paymentId,
            String expectedCurrentStatus,
            String newStatus) {

        String sql = """
            UPDATE PAYMENT
            SET PAYMENT_STATUS = ?,
                UPDATED_AT = CURRENT_TIMESTAMP(6)
            WHERE PAYMENT_ID = ?
              AND PAYMENT_STATUS = ?
            """;

        return jdbcTemplate.update(
                sql,
                newStatus,
                paymentId,
                expectedCurrentStatus
        );
    }

    public Optional<Payment> findCompletePaymentByOriginatingSystemReference(
            String originatingSystemReference) {

        String sql = """
            SELECT
                p.PAYMENT_ID,
                p.SUBMISSION_ID,
                p.AMOUNT_REMIT,
                p.CURRENCY,
                p.PAYMENT_ACTION,
                p.PAYMENT_METHOD,
                p.PAYMENT_STATUS,
                p.DT_REQ_COLLECTION,
                p.DT_LODGMENT,
                p.CREATED_AT,
                p.UPDATED_AT,
                p.ID_INTERNAL,
                p.TX_ORIGIN_SYSTEM_REF,

                dd.DEBTOR_NAME,
                dd.DEBTOR_IBAN,
                dd.DEBTOR_BIC,
                dd.CREDITOR_NAME,
                dd.CREDITOR_ID,
                dd.CREDITOR_IBAN,
                dd.CREDITOR_BIC,
                dd.ID_UMR,
                dd.MANDATE_SIGNATURE_DATE,
                dd.SEQUENCE_TYPE,

                cp.CARD_TOKEN,
                cp.MERCHANT_ID,
                cp.AUTHORIZATION_REFERENCE

            FROM PAYMENT p

            LEFT JOIN DIRECT_DEBIT_PAYMENT dd
                ON p.PAYMENT_ID = dd.PAYMENT_ID

            LEFT JOIN CARD_PAYMENT cp
                ON p.PAYMENT_ID = cp.PAYMENT_ID

            WHERE p.TX_ORIGIN_SYSTEM_REF = ?

            LIMIT 1
            """;

        return jdbcTemplate.query(
                        sql,
                        (rs, rowNum) -> {

                            String paymentId = rs.getString("PAYMENT_ID");
                            String submissionId = rs.getString("SUBMISSION_ID");

                            BigDecimal amountRemit =
                                    rs.getBigDecimal("AMOUNT_REMIT");

                            String currency = rs.getString("CURRENCY");

                            LocalDate requestedCollectionDate =
                                    rs.getDate("DT_REQ_COLLECTION").toLocalDate();

                            LocalDate lodgementDate =
                                    rs.getDate("DT_LODGMENT").toLocalDate();

                            PaymentAction paymentAction =
                                    PaymentAction.valueOf(
                                            rs.getString("PAYMENT_ACTION")
                                    );

                            PaymentMethod paymentMethod =
                                    PaymentMethod.valueOf(
                                            rs.getString("PAYMENT_METHOD")
                                    );

                            PaymentStatus paymentStatus =
                                    PaymentStatus.valueOf(
                                            rs.getString("PAYMENT_STATUS")
                                    );

                            Timestamp createdTimestamp =
                                    rs.getTimestamp("CREATED_AT");

                            Timestamp updatedTimestamp =
                                    rs.getTimestamp("UPDATED_AT");

                            Instant createdAt = createdTimestamp.toInstant();
                            Instant updatedAt = updatedTimestamp.toInstant();

                            Integer idInternal =
                                    rs.getObject("ID_INTERNAL", Integer.class);

                            String originSystemReference =
                                    rs.getString("TX_ORIGIN_SYSTEM_REF");

                            return switch (paymentMethod) {

                                case DIRECT_DEBIT -> {

                                    Date signatureDate =
                                            rs.getDate("MANDATE_SIGNATURE_DATE");

                                    yield new DirectDebitPayment(
                                            paymentId,
                                            submissionId,
                                            amountRemit,
                                            currency,
                                            idInternal,
                                            paymentAction,
                                            paymentStatus,
                                            originSystemReference,
                                            requestedCollectionDate,
                                            lodgementDate,
                                            null,
                                            null,
                                            createdAt,
                                            updatedAt,

                                            rs.getString("DEBTOR_NAME"),
                                            rs.getString("DEBTOR_IBAN"),
                                            rs.getString("DEBTOR_BIC"),

                                            rs.getString("CREDITOR_NAME"),
                                            rs.getString("CREDITOR_ID"),
                                            rs.getString("CREDITOR_IBAN"),
                                            rs.getString("CREDITOR_BIC"),

                                            rs.getString("ID_UMR"),

                                            SequenceType.valueOf(rs.getString("SEQUENCE_TYPE"))
                                    );
                                }

                                case CARD -> new CardPayment(
                                        paymentId,
                                        submissionId,
                                        amountRemit,
                                        currency,
                                        idInternal,
                                        paymentAction,
                                        paymentStatus,
                                        originSystemReference,
                                        requestedCollectionDate,
                                        lodgementDate,
                                        null,
                                        null,
                                        createdAt,
                                        updatedAt,


                                        rs.getString("CARD_TOKEN"),
                                        rs.getString("MERCHANT_ID"),
                                        rs.getString("AUTHORIZATION_REFERENCE")
                                );
                                case FLEXIBLE_DIRECT_DEBIT -> null;
                                case SDA -> null;
                                case CHEQUE -> null;
                            };
                        },
                        originatingSystemReference
                )
                .stream()
                .findFirst();
    }

    public int updatePaymentStatusIfAllowed(String paymentId, String paymentStatus) {

        String sql = """
            UPDATE PAYMENT
            SET PAYMENT_STATUS = ?,
                UPDATED_AT = CURRENT_TIMESTAMP(6)
            WHERE PAYMENT_ID = ?
              AND PAYMENT_STATUS IN (
                  'XML_GENERATED',
                  'SUBMITTED',
                  'PENDING_CONFIRMATION'
              )
            """;

        return jdbcTemplate.update(sql, paymentStatus, paymentId);
    }

    public Optional<PaymentStatus> findPaymentStatus(String paymentId) {

        String sql = """
            SELECT PAYMENT_STATUS
            FROM PAYMENT
            WHERE PAYMENT_ID = ?
            """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> PaymentStatus.valueOf(
                        rs.getString("PAYMENT_STATUS")
                ),
                paymentId
        ).stream().findFirst();
    }


    public int updatePaymentStatus(
            String paymentId,
            PaymentStatus expectedStatus,
            PaymentStatus newStatus) {

        String sql = """
            UPDATE PAYMENT
            SET PAYMENT_STATUS = ?,
                UPDATED_AT = CURRENT_TIMESTAMP(6)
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

    private RowMapper<PaymentRecord> paymentRecordRowMapper() {

        return (rs, rowNum) -> new PaymentRecord(
                rs.getString("PAYMENT_ID"),
                rs.getString("SUBMISSION_ID"),
                rs.getBigDecimal("AMOUNT_REMIT"),
                rs.getString("CURRENCY"),
                rs.getString("PAYMENT_ACTION") == null
                        ? null
                        : PaymentAction.valueOf(
                        rs.getString("PAYMENT_ACTION")
                ),
                PaymentMethod.valueOf(
                        rs.getString("PAYMENT_METHOD")
                ),
                PaymentStatus.valueOf(
                        rs.getString("PAYMENT_STATUS")
                ),
                rs.getString("TX_ORIGIN_SYSTEM_REF"),
                rs.getDate("DT_REQ_COLLECTION").toLocalDate(),
                rs.getDate("DT_LODGMENT").toLocalDate(),
                rs.getDate("DT_REJECTED").toLocalDate(),
                rs.getDate("CREDITED_DATE").toLocalDate(),
                rs.getTimestamp("CREATED_AT").toInstant(),
                rs.getTimestamp("UPDATED_AT").toInstant(),
                rs.getObject("ID_INTERNAL", Integer.class)
        );
    }
}

