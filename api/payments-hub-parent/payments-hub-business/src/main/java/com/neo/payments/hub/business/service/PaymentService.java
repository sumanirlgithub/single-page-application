package com.neo.payments.hub.business.service;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.web.Environment;

public interface PaymentService<T extends Payment> {

    T processPayment(T payment, Environment environment);
}