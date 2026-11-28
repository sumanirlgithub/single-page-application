package com.neo.payments.hub.contract.payment;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "paymentMethod", visible = true)
public class DirectDebitPaymentDTO extends PaymentDTO {

    private static final long serialVersionID = 1L;

    private String idUmr;

    private String debtorName;

    private String debtorIban;

    private String debtorBic;

    private String creditorName;

    private String creditorId;

    private String creditorIban;

    private String creditorBic;

    private String mandateId;

    private LocalDate mandateSignatureDate;

    private String sequenceType;

}