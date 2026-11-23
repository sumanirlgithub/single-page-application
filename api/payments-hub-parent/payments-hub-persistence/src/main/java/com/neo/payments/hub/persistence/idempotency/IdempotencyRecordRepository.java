package com.neo.payments.hub.persistence.idempotency;

import com.neo.payments.hub.model.idempotency.IdempotencyRecord;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class IdempotencyRecordRepository {

    private static final String SELECT_BY_CLIENT_AND_KEY = """
        SELECT id_idempotency, client_id, idempotency_key, operation, request_hash, resource_id
            FROM tbidempotency
        WHERE client_id = ?
            AND idempotency_key = ?
        """;

    private static final String INSERT = """
            INSERT INTO tbidempotency
                (id_idempotency, client_id, idempotency_key, operation, request_hash, created_at)
            VALUES(?, ?, ?, ?, ?, ?)
            """;

    private static final String MARK_COMPLETED = """
            UPDATE tbidempotency
                SET resource_id = ?, completed_at = ?
            WHERE id_idempotency = ?
            """;

    private static final RowMapper<IdempotencyRecord> ROW_MAPPER = (rs, rowNum) -> {
      String resourceId = rs.getString("resource_id");
      String nullableResourceId = rs.wasNull() ? null : resourceId;
      return new IdempotencyRecord(
              rs.getString("ID_IDEMPOTENCY"),
              rs.getString("client_id"),
              rs.getString("idempotency_key"),
              rs.getString("operation"),
              rs.getString("request_hash"),
              nullableResourceId
      );
    };

    private final JdbcTemplate jdbcTemplate;

    public IdempotencyRecordRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<IdempotencyRecord> findByClientIdAndIdempotencyKey(String clientId, String key) {
        return jdbcTemplate.query(SELECT_BY_CLIENT_AND_KEY, ROW_MAPPER, clientId, key)
                .stream()
                .findFirst();
    }

    public void insert(IdempotencyRecord claim) {
        jdbcTemplate.update(
                INSERT,
                claim.id(),
                claim.clientId(),
                claim.idempotencyKey(),
                claim.operation(),
                claim.requestHash(),
                Timestamp.from(Instant.now()));
    }

    public void markCompleted(
            String id,
            String resourceId) {
        Optional.of(jdbcTemplate.update(MARK_COMPLETED, resourceId, Timestamp.from(Instant.now()), id ))
                .filter(updated -> updated == 1)
                .orElseThrow(() -> new IncorrectResultSizeDataAccessException(1, 0));
    }

}