package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentPersistenceManager {

    private final List<PaymentDetailsRepository<? extends Payment>> paymentPersistenceList;

    public PaymentDetailsRepository<?> getRelevantDao(
            PaymentMethod paymentMethod) {

        return paymentPersistenceList.stream()
                .filter(strategy -> strategy.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No payment persistence strategy found for payment method: "
                                + paymentMethod
                ));
    }

    @SuppressWarnings("unchecked")
    public <T extends Payment> PaymentDetailsRepository<T> getTypedPersistence(ApplicableWrapper applicableWrapper) {
        return (PaymentDetailsRepository<T>) getRelevantDao(applicableWrapper.getPaymentMethod());
    }

}