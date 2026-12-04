
package com.neo.payments.hub.contract.payment;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class DirectDebitPaymentResponse extends PaymentResponse {

    private String idUmr;

    private String debtorName;

    private String debtorIban;

    private String debtorBic;

    private String creditorName;

    private String creditorId;

    private String creditorIban;

    private String creditorBic;

    private SequenceType sequenceType;
}
