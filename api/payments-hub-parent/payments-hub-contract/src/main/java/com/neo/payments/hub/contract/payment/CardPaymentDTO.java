package com.neo.payments.hub.contract.payment;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "paymentMethod", visible = true)
public class CardPaymentDTO extends PaymentDTO {

    private String idUmr;

    private String cardToken;

    private String merchantId;

    private String authorizationReference;

}