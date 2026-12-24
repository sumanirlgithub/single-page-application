package com.neo.payments.hub.contract.payment;

public enum PaymentStatus {
    RECEIVED,
    XML_GENERATED,
    SUBMITTED,
    PENDING_CONFIRMATION,
    COLLECTED,
    REJECTED,
    FAILED
}