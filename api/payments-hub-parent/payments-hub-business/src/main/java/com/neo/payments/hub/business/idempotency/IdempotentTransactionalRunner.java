package com.neo.payments.hub.business.idempotency;

import com.neo.payments.hub.model.idempotency.IdempotencyRecord;
import com.neo.payments.hub.persistence.idempotency.IdempotencyRecordRepository;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

@Component
@RequiredArgsConstructor
public class IdempotentTransactionalRunner {

    private final IdempotencyRecordRepository idempotencyRecordRepository;

    @Transactional(rollbackFor = Exception.class,
    timeoutString = "${payments.idempotency.tx-timeout-seconds:60}")
    public <T> T claimAndRun(IdempotencyRecord idempotencyRecord,
                             Supplier<T> work,
                             Function<T, String> idOf) {

        try {
            idempotencyRecordRepository.insert(idempotencyRecord);
        } catch (DuplicateKeyException ex) {
            throw new IdempotencyKeyAlreadyClaimedException("Idempotency key has already been claimed", ex);
        }
        // Run payment creation only after the claim succeeds.
        T result = work.get();
        // Refuse to commit a payment we could not replay later: roll everything back instead.
        String resourceId = Optional.ofNullable(idOf.apply(result))
                .filter(StringUtils::isNotBlank)
                .orElseThrow(() -> new IllegalStateException(
                        "Resource id not populated after processing; cannot record idempotency result"));

        // Save the generated payment ID against the idempotency record.
        idempotencyRecordRepository.markCompleted(idempotencyRecord.id(), resourceId);
        return result;

    }
}
