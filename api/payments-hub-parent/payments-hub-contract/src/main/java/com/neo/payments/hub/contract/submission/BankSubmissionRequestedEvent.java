package com.neo.payments.hub.contract.submission;

public record BankSubmissionRequestedEvent(
        String correlationId,
        Long outboxId,
        String paymentId,
        String pain008Xml,
        String idempotencyKey
) {}