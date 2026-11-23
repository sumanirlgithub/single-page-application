package com.neo.payments.hub.business.strategy.existingpayment;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;

import java.util.Optional;

public interface ExistingPaymentResolver<T> {

    Optional<T> findExisting(Payment paymentRecord);

    boolean isApplicable(ApplicableWrapper applicableWrapper);
}