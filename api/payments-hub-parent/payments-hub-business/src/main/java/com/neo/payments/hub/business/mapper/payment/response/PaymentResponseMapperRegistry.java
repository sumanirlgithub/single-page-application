package com.neo.payments.hub.business.mapper.payment.response;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentResponseMapperRegistry {

    private final List<PaymentResponseMapper> paymentResponseMappers;

    public PaymentResponseMapper getMapper(PaymentMethod paymentMethod) {

        return paymentResponseMappers.stream()
                .filter(mapper -> mapper.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No PaymentResponseMapper found for payment method: "
                                + paymentMethod
                ));
    }
}