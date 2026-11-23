package com.neo.payments.hub.business.strategy.existingpayment;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@Slf4j
@RequiredArgsConstructor
public class DefaultExistingPaymentResolver implements ExistingPaymentResolver<PaymentRecord> {

    @Override
    public Optional<PaymentRecord> findExisting(Payment paymentRecord) {
        return Optional.empty();
    }

    @Override
    public boolean isApplicable(ApplicableWrapper applicableWrapper) {
        return false;
    }
}
