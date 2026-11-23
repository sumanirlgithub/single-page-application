package com.neo.payments.hub.model.wrapper;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import lombok.Data;
import lombok.RequiredArgsConstructor;

@Data
@RequiredArgsConstructor
public class ApplicableWrapper {

    private final PaymentMethod paymentMethod;

    private final String department;

}
