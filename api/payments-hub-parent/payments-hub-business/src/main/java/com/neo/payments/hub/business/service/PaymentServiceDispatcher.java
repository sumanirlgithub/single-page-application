package com.neo.payments.hub.business.service;

import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.web.Environment;

public interface PaymentServiceDispatcher {

    boolean isApplicable(PaymentMethod paymentMethod);

    Payment dispatch(Payment payment, Environment environment);
}