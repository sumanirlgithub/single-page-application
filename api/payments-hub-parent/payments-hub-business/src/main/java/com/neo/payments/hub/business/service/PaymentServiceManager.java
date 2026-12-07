
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.contract.payment.PaymentMethod;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentServiceManager {

    private final List<PaymentServiceDispatcher> paymentServices;

    public PaymentServiceDispatcher getRelevantService(
            PaymentMethod paymentMethod) {

        return paymentServices.stream()
                .filter(service -> service.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No payment service found for payment method: "
                                + paymentMethod
                ));
    }
}
