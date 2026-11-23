package com.neo.payments.hub.business.service;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentRecord;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.persistence.strategy.PaymentPersistence;
import com.neo.payments.hub.persistence.strategy.PaymentPersistenceStrategyManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentQueryService {

    private final PaymentRepository paymentRepository;

    private final PaymentPersistenceStrategyManager
            paymentPersistenceStrategyManager;

    public Payment getPaymentById(String paymentId) {

        log.info("Retrieving payment. paymentId={}", paymentId);

        PaymentRecord paymentRecord = paymentRepository
                .findRecordByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment not found: " + paymentId
                ));

        PaymentPersistence<?> persistenceStrategy = paymentPersistenceStrategyManager.getTypedPersistence(
                new ApplicableWrapper(paymentRecord.paymentMethod(), "REVENUE"));
        return persistenceStrategy.findPaymentDetails(paymentRecord);
    }
}