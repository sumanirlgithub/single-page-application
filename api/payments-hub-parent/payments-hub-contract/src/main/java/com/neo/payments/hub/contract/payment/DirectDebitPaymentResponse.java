package com.neo.payments.hub.contract.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record DirectDebitPaymentResponse(

        String originatingSystemReference,

        Integer idInternal,

        String paymentId,

        String submissionId,

        BigDecimal amountRemit,

        String currency,

        LocalDate paymentDate,

        PaymentAction paymentAction,

        PaymentMethod paymentMethod,

        PaymentStatus paymentStatus,

        String debtorName,

        String debtorIban,

        String debtorBic,

        String creditorName,

        String creditorId,

        String creditorIban,

        String creditorBic,

        String mandateId,

        String idUmr,

        LocalDate mandateSignatureDate,

        String sequenceType,

        Instant createdAt,

        Instant updatedAt

) implements PaymentResponse {
}