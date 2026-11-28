package com.neo.payments.hub.business.mapper.payment;

import com.neo.payments.hub.contract.payment.PaymentDTO;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PaymentMapperRegistry {

    private final List<PaymentMapper> paymentMappers;

    public PaymentMapperRegistry(List<PaymentMapper> paymentMappers) {
        this.paymentMappers = paymentMappers;
    }

    public PaymentMapper getMapper(PaymentDTO paymentDTO) {

        return paymentMappers.stream()
                .filter(mapper -> mapper.isApplicable(paymentDTO))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No mapper found for payment request: "
                                + paymentDTO.getClass().getSimpleName()
                ));
    }
}