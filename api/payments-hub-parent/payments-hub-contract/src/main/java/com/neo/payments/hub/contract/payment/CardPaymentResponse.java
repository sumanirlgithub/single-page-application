package com.neo.payments.hub.contract.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record CardPaymentResponse(

        Integer idInternal,

        String paymentId,

        String submissionId,

        BigDecimal amountRemit,

        String currency,

        LocalDate paymentDate,

        PaymentAction paymentAction,

        PaymentMethod paymentMethod,

        PaymentStatus paymentStatus,

        String cardToken,

        String merchantId,

        String authorizationReference,

        Instant createdAt,

        Instant updatedAt

) implements PaymentResponse {
}