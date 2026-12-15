package com.neo.payments.hub.contract.payment;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@JsonPropertyOrder({
        "paymentId",
        "submissionId",
        "originatingSystemReference",
        "idUmr",
        "amountRemit",
        "currency",
        "lodgmentDate",
        "paymentAction",
        "paymentMethod",
        "paymentStatus",
        "sequenceType",
        "debtorName",
        "debtorIban",
        "debtorBic",
        "creditorName",
        "creditorId",
        "creditorIban",
        "creditorBic",
        "createdAt",
        "updatedAt"
})
@Getter
@Setter
public abstract class PaymentResponse {

    private String originatingSystemReference;

    private String paymentId;

    private String submissionId;

    private BigDecimal amountRemit;

    private String currency;

    private LocalDate lodgmentDate;

    private PaymentAction paymentAction;

    private PaymentMethod paymentMethod;

    private PaymentStatus paymentStatus;

    private Instant createdAt;

    private Instant updatedAt;
}