package com.neo.payments.hub.contract.payment.status;

public enum PaymentStatusChangeOutcome {
    UPDATED,
    ALREADY_AT_TARGET,
    INVALID_TRANSITION,
    CONCURRENT_CHANGE,
    PAYMENT_NOT_FOUND
}