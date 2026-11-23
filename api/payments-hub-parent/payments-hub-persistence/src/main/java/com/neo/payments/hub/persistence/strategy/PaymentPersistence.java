package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;

public interface PaymentPersistence<T extends Payment> {

    boolean isApplicable(PaymentMethod paymentMethod);

    Class<T> getPaymentType();

    void save(T payment);

    T findPaymentDetails(PaymentRecord record);

    default void savePayment(Payment payment) {
        save(getPaymentType().cast(payment));
    }
}