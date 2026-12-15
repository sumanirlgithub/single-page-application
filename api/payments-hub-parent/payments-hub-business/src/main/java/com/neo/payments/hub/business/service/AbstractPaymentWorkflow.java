
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.processor.PaymentProcessor;
import com.neo.payments.hub.business.processor.PaymentProcessorManager;
import com.neo.payments.hub.contract.enums.ErrorMessages;
import com.neo.payments.hub.contract.exception.PaymentsHubServiceException;
import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.model.payment.PaymentProcessingResult;
import com.neo.payments.hub.model.web.Environment;
import com.neo.payments.hub.persistence.payment.PaymentRepository;

import lombok.extern.slf4j.Slf4j;

import org.springframework.dao.DuplicateKeyException;

import java.util.Optional;

@Slf4j
public abstract class AbstractPaymentWorkflow<T extends Payment> implements PaymentServiceDispatcher {

    protected final PaymentProcessorManager paymentProcessorManager;
    protected final PaymentRepository paymentRepository;

    protected AbstractPaymentWorkflow(
            PaymentProcessorManager paymentProcessorManager,
            PaymentRepository paymentRepository) {

        this.paymentProcessorManager = paymentProcessorManager;
        this.paymentRepository = paymentRepository;
    }

    /**
     * Returns the concrete payment type handled by this workflow.
     */
    protected abstract Class<T> paymentType();

    /**
     * Common dispatch implementation.
     *
     * Converts Payment into the concrete payment type using
     * the Class<T> type token.
     */
    @Override
    public final Payment dispatch(
            Payment payment,
            Environment environment) {

        if (payment == null) {
            throw new IllegalArgumentException(
                    "Payment must not be null"
            );
        }

        if (!paymentType().isInstance(payment)) {
            throw new IllegalArgumentException(
                    "Unsupported payment type for "
                            + getClass().getSimpleName()
                            + ". Expected: "
                            + paymentType().getSimpleName()
                            + ", received: "
                            + payment.getClass().getSimpleName()
            );
        }

        T typedPayment = paymentType().cast(payment);

        return processPayment(typedPayment, environment);
    }

    protected abstract T preparePayment(
            T payment,
            Environment environment);

    protected abstract Optional<T> findExistingPayment(T payment);

    protected abstract Optional<T> handleDuplicateOnSave(T payment);

    protected abstract void afterPaymentSaved(
            T payment,
            PaymentProcessingResult processingResult);

    /**
     * Common payment-processing workflow.
     */
    public T processPayment(
            T payment,
            Environment environment) {

        T preparedPayment = preparePayment(payment, environment);

        Optional<T> existingPayment =
                findExistingPayment(preparedPayment);

        if (existingPayment.isPresent()) {
            log.warn(
                    "Payment already exists. paymentId={}",
                    existingPayment.get().getPaymentId()
            );

            /* either you can throw an exception or replay existing record */
            throw new PaymentsHubServiceException(ErrorMessages.DUPLICATE_PAYMENT_SUBMISSION.getErrorCode(), ErrorMessages.DUPLICATE_PAYMENT_SUBMISSION.getErrorDesc());
            //return existingPayment.get();
        }

        PaymentProcessor processor =
                paymentProcessorManager.getRelevantProcessor(environment);

        PaymentProcessingResult processingResult =
                processor.process(preparedPayment);

        try {
            // store into payment table
            paymentRepository.storePayment(preparedPayment);

        } catch (DuplicateKeyException exception) {

            log.warn(
                    "Duplicate key encountered while saving payment. paymentId={}",
                    preparedPayment.getPaymentId()
            );

            Optional<T> duplicatePayment =
                    handleDuplicateOnSave(preparedPayment);

            if (duplicatePayment.isPresent()) {
                return duplicatePayment.get();
            }

            throw exception;
        }

        afterPaymentSaved(preparedPayment, processingResult);

        return preparedPayment;
    }
}