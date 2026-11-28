package com.neo.payments.hub.business.mapper.payment;

import com.neo.payments.hub.contract.payment.PaymentDTO;
import com.neo.payments.hub.model.payment.Payment;

import java.time.Instant;

public interface PaymentMapper {

    boolean isApplicable(PaymentDTO paymentDTO);

    Payment toDomain(
            PaymentDTO paymentDTO,
            String paymentId,
            Instant now
    );
}