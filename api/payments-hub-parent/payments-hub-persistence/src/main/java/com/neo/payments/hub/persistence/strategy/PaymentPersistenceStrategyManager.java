package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentPersistenceStrategyManager {

    private final List<PaymentPersistence<?>> strategies;

    public PaymentPersistence<?> getStrategy(
            PaymentMethod paymentMethod) {

        return strategies.stream()
                .filter(strategy -> strategy.isApplicable(paymentMethod))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No payment persistence strategy found for payment method: "
                                + paymentMethod
                ));
    }
}