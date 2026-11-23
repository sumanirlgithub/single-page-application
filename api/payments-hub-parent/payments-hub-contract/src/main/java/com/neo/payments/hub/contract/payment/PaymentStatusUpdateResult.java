package com.neo.payments.hub.contract.payment;

public record PaymentStatusUpdateResult(
        String paymentId,
        boolean success,
        String message
) {
}