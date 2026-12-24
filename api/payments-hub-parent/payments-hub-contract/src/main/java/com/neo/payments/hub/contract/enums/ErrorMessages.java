package com.neo.payments.hub.contract.enums;

import lombok.Getter;

/**
 * This class has all the error codes and description
 */
@Getter
public enum ErrorMessages {

    NO_RECORDS_FOUND("no.records.found", "No Records found"),
    UNKNOWN_ERROR("unknown.error", "Unknown error while processing the request. Please contact support team"),
    UNAUTHORIZED_ACCESS("unauthorized.access", "Unauthorized access for sensitive case user"),
    ACTION_NOT_SUPPORTED("action.not.supported", "Action not supported"),
    DUPLICATE_MANDATE_SUBMISSION("duplicate.mandate.exist", "Direct Debit mandate already created with the same originatingSystemReference"),
    DUPLICATE_PAYMENT_SUBMISSION("duplicate.payment.exist", "Payment already created with the same originatingSystemReference"),
    INVALID_CREDITED_DATE("invalid.credited.data", "Credited date is invalid");

    private final String errorCode;
    private final String errorDesc;

    ErrorMessages(String errorCode, String errorDesc) {
        this.errorCode = errorCode;
        this.errorDesc = errorDesc;
    }
}
