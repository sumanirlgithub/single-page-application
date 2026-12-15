
package com.neo.payments.hub.contract.payment;

public enum PaymentStatus {
    RECEIVED,
    XML_GENERATED,
    SUBMITTED,
    SUBMISSION_FAILED,
    PENDING_CONFIRMATION,
    COLLECTED,
    REJECTED
}