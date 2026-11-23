package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentPersistenceStrategyManager {

    private final List<PaymentPersistence<? extends Payment>> strategies1;
    private final List<PaymentPersistence<?>> strategies2;

    public PaymentPersistence<?> getRelevantDao(
            PaymentMethod paymentMethod) {

        return strategies1.stream()
                .filter(strategy -> strategy.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No payment persistence strategy found for payment method: "
                                + paymentMethod
                ));
    }

    @SuppressWarnings("unchecked")
    public <T extends Payment> PaymentPersistence<T> getTypedPersistence(ApplicableWrapper applicableWrapper) {
        return (PaymentPersistence<T>) getRelevantDao(applicableWrapper.getPaymentMethod());
    }

    public PaymentPersistence<?> getStrategy2(
            PaymentMethod paymentMethod) {

        return strategies2.stream()
                .filter(strategy -> strategy.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No payment persistence strategy found for payment method: "
                                + paymentMethod
                ));
    }

}