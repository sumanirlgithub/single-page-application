
package com.neo.payments.hub.contract.payment;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CardPaymentResponse extends PaymentResponse {

    private String cardToken;

    private String merchantId;

    private String authorizationReference;
}
