package com.neo.payments.hub.business.mapper.payment.response;

import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.Payment;

public abstract class AbstractPaymentResponseMapper implements PaymentResponseMapper {

    public void mapCommonProperties(
            Payment payment,
            PaymentResponse response) {

        response.setOriginatingSystemReference(
                payment.getOriginatingSystemReference()
        );

        response.setPaymentId(payment.getPaymentId());
        response.setSubmissionId(payment.getSubmissionId());
        response.setAmountRemit(payment.getAmountRemit());
        response.setCurrency(payment.getCurrency());
        response.setLodgmentDate(payment.getLodgmentDate());
        response.setPaymentAction(payment.getPaymentAction());
        response.setPaymentMethod(payment.getPaymentMethod());
        response.setPaymentStatus(payment.getPaymentStatus());
        response.setCreatedAt(payment.getCreatedAt());
        response.setUpdatedAt(payment.getUpdatedAt());
    }
}