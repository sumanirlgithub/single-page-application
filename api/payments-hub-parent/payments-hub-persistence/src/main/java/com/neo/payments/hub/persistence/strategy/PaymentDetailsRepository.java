
package com.neo.payments.hub.persistence.strategy;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;

public interface PaymentDetailsRepository {

    boolean isApplicable(PaymentMethod paymentMethod);

    void save(Payment payment);

    Payment findPaymentDetails(PaymentRecord record);
}
