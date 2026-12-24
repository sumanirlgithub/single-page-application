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

        List<PaymentServiceDispatcher> applicableServices =
                paymentServices.stream()
                        .filter(service -> service.isApplicable(paymentMethod))
                        .toList();

        if (applicableServices.isEmpty()) {
            throw new IllegalStateException(
                    "No payment service found for payment method: " + paymentMethod
            );
        }

        if (applicableServices.size() > 1) {
            throw new IllegalStateException(
                    "Multiple payment services found for payment method: " + paymentMethod
            );
        }

        return applicableServices.getFirst();
    }
}