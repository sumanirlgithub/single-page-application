package com.neo.payments.hub.persistence.submission;

import com.neo.payments.hub.model.submission.BankSubmissionOutboxEvent;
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
import java.util.Objects;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class BankSubmissionOutboxRepository {

    private final JdbcTemplate jdbcTemplate;

    public BankSubmissionOutboxEvent save(
            BankSubmissionOutboxEvent event) {

        String sql = """
                INSERT INTO BANK_SUBMISSION_OUTBOX (
                    CORRELATION_ID,
                    PAYMENT_ID,
                    EVENT_TYPE,
                    EVENT_STATUS,
                    RETRY_COUNT,
                    PAIN008_XML,
                    CREATED_AT,
                    PUBLISHED_AT
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            ps.setString(1, event.correlationId());
            ps.setString(2, event.paymentId());
            ps.setString(3, event.eventType());
            ps.setString(4, event.eventStatus());
            ps.setInt(5, event.retryCount());
            ps.setString(6, event.pain008Xml());
            ps.setTimestamp(7, Timestamp.from(event.createdAt()));

            ps.setTimestamp(
                    8,
                    event.publishedAt() != null
                            ? Timestamp.from(event.publishedAt())
                            : null
            );

            return ps;
        }, keyHolder);

        Long generatedId = Objects.requireNonNull(keyHolder.getKey()).longValue();

        return new BankSubmissionOutboxEvent(
                generatedId,
                event.correlationId(),
                event.paymentId(),
                event.eventType(),
                event.eventStatus(),
                event.retryCount(),
                event.pain008Xml(),
                event.createdAt(),
                event.publishedAt()
        );
    }

    /**
     * Atomically claims pending events for one publisher instance.
     *
     * The transaction locks eligible rows, assigns the claim token,
     * and returns the claimed events. The transaction commits before
     * the caller starts publishing to Kafka.
     */
    @Transactional
    public List<BankSubmissionOutboxEvent> claimPendingEvents(
            int limit,
            String claimToken,
            Duration leaseDuration) {

        if (limit <= 0) {
            throw new IllegalArgumentException(
                    "Batch size must be greater than zero"
            );
        }

        if (claimToken == null || claimToken.isBlank()) {
            throw new IllegalArgumentException(
                    "Claim token must not be blank"
            );
        }

        if (leaseDuration == null || leaseDuration.isZero()
                || leaseDuration.isNegative()) {
            throw new IllegalArgumentException(
                    "Lease duration must be greater than zero"
            );
        }

        String selectSql = """
            SELECT OUTBOX_ID
            FROM BANK_SUBMISSION_OUTBOX
            WHERE (
                EVENT_STATUS = 'PENDING'
                AND (
                    NEXT_ATTEMPT_AT IS NULL
                    OR NEXT_ATTEMPT_AT <= CURRENT_TIMESTAMP(6)
                )
            )
            OR (
                EVENT_STATUS = 'PROCESSING'
                AND LEASE_UNTIL <= CURRENT_TIMESTAMP(6)
            )
            ORDER BY OUTBOX_ID
            LIMIT ?
            FOR UPDATE SKIP LOCKED
            """;

        List<Long> outboxIds = jdbcTemplate.query(
                selectSql,
                (rs, rowNum) -> rs.getLong("OUTBOX_ID"),
                limit
        );

        if (outboxIds.isEmpty()) {
            return List.of();
        }

        String updateSql = """
                UPDATE BANK_SUBMISSION_OUTBOX
                SET EVENT_STATUS = 'PROCESSING',
                    CLAIM_TOKEN = ?,
                    CLAIMED_AT = CURRENT_TIMESTAMP(6),
                    LEASE_UNTIL = DATE_ADD(
                        CURRENT_TIMESTAMP(6),
                        INTERVAL ? SECOND
                    )
                WHERE OUTBOX_ID = ?
                """;

        long leaseSeconds = leaseDuration.toSeconds();

        for (Long outboxId : outboxIds) {
            jdbcTemplate.update(
                    updateSql,
                    claimToken,
                    leaseSeconds,
                    outboxId
            );
        }

        String claimedEventsSql = """
                SELECT OUTBOX_ID,
                       CORRELATION_ID,
                       PAYMENT_ID,
                       EVENT_TYPE,
                       EVENT_STATUS,
                       RETRY_COUNT,
                       PAIN008_XML,
                       CREATED_AT,
                       PUBLISHED_AT
                FROM BANK_SUBMISSION_OUTBOX
                WHERE CLAIM_TOKEN = ?
                  AND EVENT_STATUS = 'PROCESSING'
                ORDER BY OUTBOX_ID
                """;

        return jdbcTemplate.query(
                claimedEventsSql,
                (rs, rowNum) -> mapOutboxEvent(rs),
                claimToken
        );
    }

    /**
     * Marks an event as published, provided this publisher still owns it.
     */
    public int markAsPublished(
            Long outboxId,
            String claimToken) {

        String sql = """
                UPDATE BANK_SUBMISSION_OUTBOX
                SET EVENT_STATUS = 'PUBLISHED',
                    PUBLISHED_AT = CURRENT_TIMESTAMP(6),
                    CLAIM_TOKEN = NULL,
                    CLAIMED_AT = NULL,
                    LEASE_UNTIL = NULL
                WHERE OUTBOX_ID = ?
                  AND EVENT_STATUS = 'PROCESSING'
                  AND CLAIM_TOKEN = ?
                """;

        return jdbcTemplate.update(sql, outboxId, claimToken);
    }

    /**
     * Records a publication failure and releases the claim for retry.
     */
    public int incrementRetryCount(
            Long outboxId,
            String claimToken,
            long retryDelay) {

        String sql = """
            UPDATE BANK_SUBMISSION_OUTBOX
            SET EVENT_STATUS = 'PENDING',
                RETRY_COUNT = RETRY_COUNT + 1,
                NEXT_ATTEMPT_AT = TIMESTAMPADD(
                    MICROSECOND,
                    ?,
                    CURRENT_TIMESTAMP(6)
                ),
                CLAIM_TOKEN = NULL,
                CLAIMED_AT = NULL,
                LEASE_UNTIL = NULL
            WHERE OUTBOX_ID = ?
              AND EVENT_STATUS = 'PROCESSING'
              AND CLAIM_TOKEN = ?
            """;

        return jdbcTemplate.update(
                sql,
                retryDelay * 1000,
                outboxId,
                claimToken
        );
    }

    public Optional<BankSubmissionOutboxEvent> findById(
            Long outboxId) {

        String sql = """
                SELECT OUTBOX_ID,
                       CORRELATION_ID,
                       PAYMENT_ID,
                       EVENT_TYPE,
                       EVENT_STATUS,
                       RETRY_COUNT,
                       PAIN008_XML,
                       CREATED_AT,
                       PUBLISHED_AT
                FROM BANK_SUBMISSION_OUTBOX
                WHERE OUTBOX_ID = ?
                """;

        List<BankSubmissionOutboxEvent> events = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> mapOutboxEvent(rs),
                outboxId
        );

        return events.stream().findFirst();
    }

    private BankSubmissionOutboxEvent mapOutboxEvent(
            java.sql.ResultSet rs) throws java.sql.SQLException {

        Timestamp publishedAt = rs.getTimestamp("PUBLISHED_AT");

        return new BankSubmissionOutboxEvent(
                rs.getLong("OUTBOX_ID"),
                rs.getString("CORRELATION_ID"),
                rs.getString("PAYMENT_ID"),
                rs.getString("EVENT_TYPE"),
                rs.getString("EVENT_STATUS"),
                rs.getInt("RETRY_COUNT"),
                rs.getString("PAIN008_XML"),
                rs.getTimestamp("CREATED_AT").toInstant(),
                publishedAt != null ? publishedAt.toInstant() : null
        );
    }
}