package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.mapper.payment.response.PaymentResponseMapper;
import com.neo.payments.hub.business.mapper.payment.response.PaymentResponseMapperRegistry;
import com.neo.payments.hub.contract.payment.PaymentResponse;
import com.neo.payments.hub.model.payment.Payment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
@RequiredArgsConstructor
public class PaymentResponseMappingService {

    private final PaymentResponseMapperRegistry paymentResponseMapperRegistry;

    public PaymentResponse toResponse(Payment payment) {

        Objects.requireNonNull(payment, "Payment must not be null");

        PaymentResponseMapper mapper =
                paymentResponseMapperRegistry.getMapper(payment.getPaymentMethod());

        return mapper.toResponse(payment);
    }
}