package com.neo.payments.hub.business.bank.submission;

public class SubmissionValidationException extends RuntimeException {

    public SubmissionValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}