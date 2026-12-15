package com.neo.payments.hub.business.payment.status.pain002;

public record TransactionStatus(
        String paymentId,
        String transactionStatus,
        String reasonCode,
        String additionalInfo
) {
}
