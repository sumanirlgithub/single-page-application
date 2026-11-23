package com.neo.payments.hub.model.idempotency;

import java.util.Objects;
import java.util.function.Function;

public record IdempotencyOutcome<T>(
        T result,
        boolean wasReplayed
) {

    public IdempotencyOutcome {
        Objects.requireNonNull(result, "result");
    }

    public static <T> IdempotencyOutcome<T> created(T result) {
        return new IdempotencyOutcome<>(result, false);
    }

    public static <T> IdempotencyOutcome<T> replayed(T result) {
        return new IdempotencyOutcome<>(result, true);
    }

    public <R> IdempotencyOutcome<R> map(
            Function<? super T, ? extends R> mapper) {

        return new IdempotencyOutcome<>(
                mapper.apply(result),
                wasReplayed
        );
    }
}