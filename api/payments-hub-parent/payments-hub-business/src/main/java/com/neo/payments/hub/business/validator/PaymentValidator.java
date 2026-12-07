package com.neo.payments.hub.business.validator;

import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;

public interface PaymentValidator<T extends PaymentDTO> {

    void validatePayment(T payment);
    boolean isApplicable(ApplicableWrapper applicableWrapper);
}
