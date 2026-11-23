package com.neo.payments.hub.model.idempotency;

import com.neo.payments.hub.contract.idempotency.IdempotentOperation;

import java.util.UUID;

public record IdempotencyRecord(
        String id,
        String clientId,
        String idempotencyKey,
        String operation,
        String requestHash,
        String resourceId
) {

    public static IdempotencyRecord claim(String clientId,
                                          String idempotencyKey,
                                          IdempotentOperation operation,
                                          String requestHash) {
        return new IdempotencyRecord(UUID.randomUUID().toString(),
                clientId, idempotencyKey, operation.name(), requestHash, null);
    }
}
