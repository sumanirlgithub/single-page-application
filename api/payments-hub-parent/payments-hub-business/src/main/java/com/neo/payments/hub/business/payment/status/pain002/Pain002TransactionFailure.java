package com.neo.payments.hub.business.payment.status.pain002;

public record Pain002TransactionFailure(
        String paymentId,
        String bankStatus,
        String errorMessage
) {
}