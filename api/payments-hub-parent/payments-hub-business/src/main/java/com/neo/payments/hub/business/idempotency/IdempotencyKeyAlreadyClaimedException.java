package com.neo.payments.hub.business.idempotency;

import org.springframework.dao.DuplicateKeyException;

public class IdempotencyKeyAlreadyClaimedException extends DuplicateKeyException {

    public IdempotencyKeyAlreadyClaimedException(String message, Throwable cause) {
        super(message, cause);
    }
}