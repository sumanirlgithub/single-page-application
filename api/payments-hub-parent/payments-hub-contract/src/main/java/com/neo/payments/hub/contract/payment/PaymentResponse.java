package com.neo.payments.hub.contract.payment;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "paymentMethod",
        visible = true
)
@JsonSubTypes({
        @JsonSubTypes.Type(
                value = DirectDebitPaymentResponse.class,
                name = "DIRECT_DEBIT"
        ),
        @JsonSubTypes.Type(
                value = CardPaymentResponse.class,
                name = "CARD"
        )
})
public interface PaymentResponse {

    String paymentId();

    String submissionId();

    PaymentMethod paymentMethod();

    PaymentStatus paymentStatus();
}