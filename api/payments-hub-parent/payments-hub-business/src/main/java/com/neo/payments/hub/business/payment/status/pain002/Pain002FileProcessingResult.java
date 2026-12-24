package com.neo.payments.hub.business.payment.status.pain002;

import java.util.List;

public record Pain002FileProcessingResult(
        int totalTransactions,
        int successfulTransactions,
        int failedTransactions,
        List<Pain002TransactionFailure> failures
) {

    public boolean isSuccessful() {
        return failedTransactions == 0;
    }
}