package com.neo.payments.hub.business.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.neo.payments.hub.contract.idempotency.IdempotentOperation;
import com.neo.payments.hub.model.idempotency.IdempotencyOutcome;
import com.neo.payments.hub.model.idempotency.IdempotencyRecord;
import com.neo.payments.hub.persistence.idempotency.IdempotencyRecordRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;

import static com.neo.payments.hub.model.constant.Constants.IDEMPOTENCY_KEY_HEADER;

@Slf4j
@Component
public class IdempotentExecutor {

    private static final Pattern VALID_KEY = Pattern.compile("^[A-Za-z0-9-]{16,64}$");

    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final IdempotentTransactionalRunner transactionalRunner;
    private final ObjectMapper canonicalMapper;

    public IdempotentExecutor(IdempotencyRecordRepository idempotencyRecordRepository,
                              IdempotentTransactionalRunner transactionalRunner,
                              ObjectMapper objectMapper) {
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.transactionalRunner = transactionalRunner;
        this.canonicalMapper = objectMapper.copy()
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    }

    public  <T>IdempotencyOutcome<T> execute(String clientId,
                                             String idempotencyKey,
                                             IdempotentOperation operation,
                                             Object request,
                                             Supplier<T> work,
                                             Function<T, String> idOf,
                                             Function<String, Optional<T>> loader) {

        requireNoOuterTransaction();
        requireValidKey(idempotencyKey);
        String requestHash = hash(operation, request);
        return idempotencyRecordRepository.findByClientIdAndIdempotencyKey(clientId, idempotencyKey)
                .map(existing -> replay(existing, operation, requestHash, loader))
                .orElseGet(() -> createOrReplay(clientId, idempotencyKey, operation, requestHash, work, idOf, loader));

    }

    private  <T> IdempotencyOutcome<T> createOrReplay( String clientId,
                                                       String idempotencyKey,
                                                       IdempotentOperation operation,
                                                       String requestHash,
                                                       Supplier<T> work,
                                                       Function<T, String> idOf,
                                                       Function<String, Optional<T>> loader) {
        try {
            T created = transactionalRunner.claimAndRun(
                    IdempotencyRecord.claim(clientId, idempotencyKey, operation, requestHash),
                    work,
                    idOf
            );

            return IdempotencyOutcome.created(created);

        } catch (IdempotencyKeyAlreadyClaimedException ex) {
            return idempotencyRecordRepository
                    .findByClientIdAndIdempotencyKey(clientId, idempotencyKey)
                    .map(existing -> replay(existing, operation, requestHash, loader))
                    .orElseThrow(() -> ex);
        }
    }

    private  <T> IdempotencyOutcome<T> replay( IdempotencyRecord existing,
                                               IdempotentOperation operation,
                                               String requestHash,
                                               Function<String, Optional<T>> loader) {

        if (!existing.operation().equalsIgnoreCase(operation.name())
            || !existing.requestHash().equalsIgnoreCase(requestHash)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    IDEMPOTENCY_KEY_HEADER + " was already used with a different request"
            );
        }

        return Optional.ofNullable(existing.resourceId())
                .flatMap(loader)
                .map(IdempotencyOutcome::replayed)
                .orElseThrow(() -> new IllegalStateException(
                        "Idempotency record " + existing.id() + " has no loadable resource"));
    }

    private static void requireNoOuterTransaction() {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException(
                    "IdempotentExecutor.execute must not be called inside an existing transaction"
            );
        }
    }

    private static void requireValidKey(String key) {
        Optional.ofNullable(key)
                .filter(value -> VALID_KEY.matcher(value).matches())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Missing or invalid " + IDEMPOTENCY_KEY_HEADER + " header"));
    }

    private String hash(IdempotentOperation operation, Object request) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update((operation.name() + "|").getBytes(StandardCharsets.UTF_8));
            digest.update(canonicalMapper.writeValueAsBytes(request));
            return HexFormat.of().formatHex(digest.digest());
        } catch (JsonProcessingException | NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
