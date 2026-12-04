package com.neo.payments.hub.business.mapper.payment.response;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.Payment;

public interface PaymentResponseMapper {

    boolean isApplicable(PaymentMethod paymentMethod);

    PaymentResponse toResponse(Payment payment);

    void mapCommonProperties(Payment payment, PaymentResponse response);
}