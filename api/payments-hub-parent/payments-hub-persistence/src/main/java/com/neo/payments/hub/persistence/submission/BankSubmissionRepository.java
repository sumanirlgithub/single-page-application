package com.neo.payments.hub.persistence.submission;

import com.neo.payments.hub.model.submission.BankSubmission;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class BankSubmissionRepository {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Atomically claims pending submissions for one worker.
     *
     * The transaction commits before the worker makes the external
     * bank HTTP request.
     */
    @Transactional
    public List<BankSubmission> claimPendingSubmissions(
            int batchSize,
            String claimToken,
            Duration leaseDuration) {

        if (batchSize <= 0) {
            throw new IllegalArgumentException(
                    "Batch size must be greater than zero"
            );
        }

        if (leaseDuration == null || leaseDuration.isZero()
                || leaseDuration.isNegative()) {
            throw new IllegalArgumentException(
                    "Lease duration must be greater than zero"
            );
        }

        String selectSql = """
                SELECT SUBMISSION_ID
                FROM BANK_SUBMISSION
                WHERE SUBMISSION_STATUS = 'PENDING'
                   OR (
                       SUBMISSION_STATUS = 'PROCESSING'
                       AND LEASE_UNTIL <= CURRENT_TIMESTAMP(6)
                   )
                ORDER BY SUBMISSION_ID
                LIMIT ?
                FOR UPDATE SKIP LOCKED
                """;

        List<Long> submissionIds = jdbcTemplate.query(
                selectSql,
                (rs, rowNum) -> rs.getLong("SUBMISSION_ID"),
                batchSize
        );

        if (submissionIds.isEmpty()) {
            return List.of();
        }

        String updateSql = """
                UPDATE BANK_SUBMISSION
                SET SUBMISSION_STATUS = 'PROCESSING',
                    CLAIM_TOKEN = ?,
                    CLAIMED_AT = CURRENT_TIMESTAMP(6),
                    LEASE_UNTIL = TIMESTAMPADD(
                        SECOND,
                        ?,
                        CURRENT_TIMESTAMP(6)
                    ),
                    UPDATED_AT = CURRENT_TIMESTAMP(6)
                WHERE SUBMISSION_ID = ?
                """;

        long leaseSeconds = leaseDuration.toSeconds();

        for (Long submissionId : submissionIds) {
            jdbcTemplate.update(
                    updateSql,
                    claimToken,
                    leaseSeconds,
                    submissionId
            );
        }

        String claimedSql = """
                SELECT SUBMISSION_ID,
                       CORRELATION_ID,
                       OUTBOX_ID,
                       PAYMENT_ID,
                       PAIN008_XML,
                       IDEMPOTENCY_KEY,
                       SUBMISSION_STATUS,
                       PROVIDER_REFERENCE,
                       RESPONSE_MESSAGE,
                       RETRY_COUNT,
                       CREATED_AT,
                       UPDATED_AT
                FROM BANK_SUBMISSION
                WHERE CLAIM_TOKEN = ?
                  AND SUBMISSION_STATUS = 'PROCESSING'
                ORDER BY SUBMISSION_ID
                """;

        return jdbcTemplate.query(
                claimedSql,
                (rs, rowNum) -> mapSubmission(rs),
                claimToken
        );
    }

    public int updatePaymentStatusForSubmission(
            Long submissionId,
            String paymentStatus) {

        String sql = """
            UPDATE PAYMENT p
            INNER JOIN BANK_SUBMISSION bs
                ON bs.PAYMENT_ID = p.PAYMENT_ID
            SET p.PAYMENT_STATUS = ?,
                p.UPDATED_AT = CURRENT_TIMESTAMP(6)
            WHERE bs.SUBMISSION_ID = ?
              AND p.PAYMENT_STATUS IN ('XML_GENERATED', 'SUBMITTED')
            """;

        return jdbcTemplate.update(
                sql,
                paymentStatus,
                submissionId
        );
    }

    /**
     * Updates the result only if this worker still owns the claim.
     */
    public int updateSubmissionResult(
            Long submissionId,
            String claimToken,
            String status,
            String providerReference,
            String responseMessage) {

        String sql = """
                UPDATE BANK_SUBMISSION
                SET SUBMISSION_STATUS = ?,
                    PROVIDER_REFERENCE = ?,
                    RESPONSE_MESSAGE = ?,
                    CLAIM_TOKEN = NULL,
                    CLAIMED_AT = NULL,
                    LEASE_UNTIL = NULL,
                    UPDATED_AT = CURRENT_TIMESTAMP(6)
                WHERE SUBMISSION_ID = ?
                  AND SUBMISSION_STATUS = 'PROCESSING'
                  AND CLAIM_TOKEN = ?
                """;

        return jdbcTemplate.update(
                sql,
                status,
                providerReference,
                responseMessage,
                submissionId,
                claimToken
        );
    }
    public BankSubmission storeSubmission(BankSubmission submission) {

        String sql = """
                INSERT INTO BANK_SUBMISSION (
                    CORRELATION_ID,
                    OUTBOX_ID,
                    PAYMENT_ID,
                    PAIN008_XML,
                    IDEMPOTENCY_KEY,
                    SUBMISSION_STATUS,
                    PROVIDER_REFERENCE,
                    RESPONSE_MESSAGE,
                    RETRY_COUNT,
                    CREATED_AT,
                    UPDATED_AT
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            ps.setString(1, submission.correlationId());
            ps.setLong(2, submission.outboxId());
            ps.setString(3, submission.paymentId());
            ps.setString(4, submission.pain008Xml());
            ps.setString(5, submission.idempotencyKey());
            ps.setString(6, submission.submissionStatus());
            ps.setString(7, submission.providerReference());
            ps.setString(8, submission.responseMessage());
            ps.setInt(9, submission.retryCount());
            ps.setTimestamp(10, Timestamp.from(submission.createdAt()));
            ps.setTimestamp(11, Timestamp.from(submission.updatedAt()));

            return ps;
        }, keyHolder);

        return new BankSubmission(
                keyHolder.getKey().longValue(),
                submission.correlationId(),
                submission.outboxId(),
                submission.paymentId(),
                submission.pain008Xml(),
                submission.idempotencyKey(),
                submission.submissionStatus(),
                submission.providerReference(),
                submission.responseMessage(),
                submission.retryCount(),
                submission.createdAt(),
                submission.updatedAt()
        );
    }


    private BankSubmission mapSubmission(
            java.sql.ResultSet rs) throws java.sql.SQLException {

        Timestamp createdAt = rs.getTimestamp("CREATED_AT");
        Timestamp updatedAt = rs.getTimestamp("UPDATED_AT");

        return new BankSubmission(
                rs.getLong("SUBMISSION_ID"),
                rs.getString("CORRELATION_ID"),
                rs.getLong("OUTBOX_ID"),
                rs.getString("PAYMENT_ID"),
                rs.getString("PAIN008_XML"),
                rs.getString("IDEMPOTENCY_KEY"),
                rs.getString("SUBMISSION_STATUS"),
                rs.getString("PROVIDER_REFERENCE"),
                rs.getString("RESPONSE_MESSAGE"),
                rs.getInt("RETRY_COUNT"),
                createdAt.toInstant(),
                updatedAt.toInstant()
        );
    }
}