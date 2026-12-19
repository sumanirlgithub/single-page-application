
package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PaymentPersistenceManager {

    private final List<PaymentDetailsRepository> paymentPersistenceList;

    public PaymentDetailsRepository getRelevantRepository(
            PaymentMethod paymentMethod) {

        List<PaymentDetailsRepository> applicableRepositories =
                paymentPersistenceList.stream()
                        .filter(repository ->
                                repository.isApplicable(paymentMethod))
                        .toList();

        if (applicableRepositories.isEmpty()) {
            throw new IllegalArgumentException(
                    "No payment details repository found for payment method: "
                            + paymentMethod
            );
        }

        if (applicableRepositories.size() > 1) {
            throw new IllegalStateException(
                    "Multiple payment details repositories found for payment method: "
                            + paymentMethod
            );
        }

        return applicableRepositories.getFirst();
    }
}
