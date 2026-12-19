
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.processor.PaymentProcessorManager;
import com.neo.payments.hub.contract.payment.PaymentMethod;
import com.neo.payments.hub.model.payment.CardPayment;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentProcessingResult;
import com.neo.payments.hub.model.web.Environment;
import com.neo.payments.hub.model.wrapper.ApplicableWrapper;
import com.neo.payments.hub.persistence.payment.PaymentRepository;

import com.neo.payments.hub.persistence.strategy.PaymentDetailsRepository;
import com.neo.payments.hub.persistence.strategy.PaymentPersistenceManager;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Optional;

@Slf4j
@Service
public class CardPaymentService extends AbstractPaymentWorkflow<CardPayment> {

    private static final String CLIENT_CONTEXT = "REVENUE";

    private final PaymentPersistenceManager paymentPersistenceManager;

    public CardPaymentService(
            PaymentRepository paymentRepository,
            PaymentWorkflowTransaction paymentWorkflowTransaction,
            PaymentPersistenceManager paymentPersistenceStrategyManager) {

        super(paymentRepository, paymentWorkflowTransaction);

        this.paymentPersistenceManager =
                paymentPersistenceStrategyManager;
    }

    @Override
    protected Class<CardPayment> paymentType() {
        return CardPayment.class;
    }

    @Override
    public boolean isApplicable(PaymentMethod paymentMethod) {
        return PaymentMethod.CARD.equals(paymentMethod);
    }

    @Override
    protected PaymentProcessingResult processPaymentSpecific(
            CardPayment payment,
            Environment environment) {

        return new PaymentProcessingResult(payment, null);
    }

    @Override
    protected CardPayment preparePayment(
            CardPayment payment,
            Environment environment) {

        validateCardPayment(payment);

        return payment;
    }

    @Override
    protected Optional<CardPayment> findExistingPayment(
            CardPayment payment) {

        return resolveExistingPayment(payment);
    }

    @Override
    protected Optional<CardPayment> handleDuplicateOnSave(
            CardPayment payment) {

        return resolveExistingPayment(payment);
    }

    private Optional<CardPayment> resolveExistingPayment(
            CardPayment payment) {

        Optional<Payment> existingPayment =
                paymentRepository.findCompletePaymentByOriginatingSystemReference(
                        payment.getOriginatingSystemReference()
                );

        return existingPayment.flatMap(existing ->
                existing instanceof CardPayment cardPayment
                        ? Optional.of(cardPayment)
                        : Optional.empty()
        );
    }

    @Override
    protected void afterPaymentSaved(
            CardPayment payment,
            PaymentProcessingResult processingResult) {

        saveCardPaymentDetails(payment);

        log.info(
                "Card payment details saved successfully. paymentId={}",
                payment.getPaymentId()
        );
    }

    private void validateCardPayment(CardPayment payment) {

        if (!StringUtils.hasText(payment.getCardToken())) {
            throw new IllegalArgumentException(
                    "Card token is required for card payment"
            );
        }

        if (!StringUtils.hasText(payment.getMerchantId())) {
            throw new IllegalArgumentException(
                    "Merchant ID is required for card payment"
            );
        }
    }

    private void saveCardPaymentDetails(CardPayment payment) {

        PaymentDetailsRepository repository =
                paymentPersistenceManager.getRelevantRepository(
                        payment.getPaymentMethod()
                );

        repository.save(payment);
    }

}
