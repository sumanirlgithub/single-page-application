package com.neo.payments.hub.model.payment;


import com.neo.payments.hub.contract.payment.PaymentAction;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentStatus;


import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record PaymentRecord(
        String paymentId,
        String submissionId,
        BigDecimal amountRemit,
        String currency,
        PaymentAction paymentAction,
        PaymentMethod paymentMethod,
        PaymentStatus paymentStatus,
        String originatingSystemReference,
        LocalDate requestedCollectionDate,
        LocalDate lodgementDate,
        LocalDate rejectedDate,
        LocalDate creditedDate,
        Instant createdAt,
        Instant updatedAt,
        Integer idInternal
) {
}