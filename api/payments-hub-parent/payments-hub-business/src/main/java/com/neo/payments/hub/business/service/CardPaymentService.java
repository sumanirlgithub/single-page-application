package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.processor.PaymentProcessorManager;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.CardPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentProcessingResult;
import com.neo.payments.hub.model.web.Environment;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.persistence.strategy.PaymentPersistence;
import com.neo.payments.hub.persistence.strategy.PaymentPersistenceStrategyManager;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@Slf4j
public class CardPaymentService extends AbstractPaymentWorkflow<CardPayment> {

    private final PaymentPersistenceStrategyManager paymentPersistenceStrategyManager;

    public CardPaymentService(
            PaymentProcessorManager paymentProcessorManager,
            PaymentRepository paymentRepository,
            PaymentPersistenceStrategyManager paymentPersistenceStrategyManager) {

        super(paymentProcessorManager, paymentRepository);

        this.paymentPersistenceStrategyManager = paymentPersistenceStrategyManager;
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.CARD.equals(paymentMethod);
    }

    @Override
    protected Class<CardPayment> paymentType() {
        return CardPayment.class;
    }

    @Override
    protected CardPayment preparePayment(
            CardPayment payment,
            Environment environment) {

        return payment;
    }

    @Override
    protected Optional<CardPayment> findExistingPayment(CardPayment payment) {

        Optional<Payment> existingPayment =
                paymentRepository.findCompletePaymentByOriginatingSystemReference(
                        payment.getOriginatingSystemReference()
                );

        return existingPayment
                .filter(CardPayment.class::isInstance)
                .map(CardPayment.class::cast);
    }

    @Override
    protected Optional<CardPayment> handleDuplicateOnSave(CardPayment payment) {
        return findExistingPayment(payment);
    }

    @Override
    protected void afterPaymentSaved(
            CardPayment payment,
            PaymentProcessingResult processingResult) {

        saveCardDetails(payment);
    }

    private void saveCardDetails(CardPayment payment) {

        PaymentPersistence<?> persistenceStrategy =
                paymentPersistenceStrategyManager.getStrategy(
                        payment.getPaymentMethod()
                );

        if (!CardPayment.class.equals(persistenceStrategy.getPaymentType())) {
            throw new IllegalStateException(
                    "Incorrect persistence strategy for payment method: "
                            + payment.getPaymentMethod()
            );
        }

        @SuppressWarnings("unchecked")
        PaymentPersistence<CardPayment> cardPersistence =
                (PaymentPersistence<CardPayment>) persistenceStrategy;

        cardPersistence.save(payment);
    }
}