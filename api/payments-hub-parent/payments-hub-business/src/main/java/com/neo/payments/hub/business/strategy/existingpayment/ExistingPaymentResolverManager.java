package com.neo.payments.hub.business.strategy.existingpayment;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ExistingPaymentResolverManager {

    private final List<ExistingPaymentResolver<PaymentRecord>> resolverList;
    private final DefaultExistingPaymentResolver defaultResolver;

    public ExistingPaymentResolver<PaymentRecord> getRelevantResolver(ApplicableWrapper applicableWrapper) {
        return resolverList.stream()
                .filter(resolver -> resolver.isApplicable(applicableWrapper))
                .findFirst()
                .orElseGet(() -> defaultResolver);
    }
}
