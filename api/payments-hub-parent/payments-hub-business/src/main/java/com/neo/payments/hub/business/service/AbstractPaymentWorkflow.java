
package com.neo.payments.hub.business.service;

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

    protected final PaymentRepository paymentRepository;

    private final PaymentWorkflowTransaction paymentWorkflowTransaction;

    protected AbstractPaymentWorkflow(
            PaymentRepository paymentRepository,
            PaymentWorkflowTransaction paymentWorkflowTransaction) {

        this.paymentRepository = paymentRepository;
        this.paymentWorkflowTransaction = paymentWorkflowTransaction;
    }

    protected abstract Class<T> paymentType();

    protected abstract T preparePayment(
            T payment,
            Environment environment);

    protected abstract Optional<T> findExistingPayment(T payment);

    protected abstract Optional<T> handleDuplicateOnSave(T payment);

    protected abstract PaymentProcessingResult processPaymentSpecific(
            T payment,
            Environment environment);

    protected abstract void afterPaymentSaved(
            T payment,
            PaymentProcessingResult processingResult);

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

    public T processPayment(
            T payment,
            Environment environment) {

        // Step 1: Prepare payment.
        // For direct debit, this performs the external mandate lookup.
        T preparedPayment = preparePayment(payment, environment);

        // Step 2: Check for an existing payment.
        Optional<T> existingPayment =
                findExistingPayment(preparedPayment);

        if (existingPayment.isPresent()) {
            throw new PaymentsHubServiceException(
                    ErrorMessages.DUPLICATE_PAYMENT_SUBMISSION.getErrorCode(),
                    ErrorMessages.DUPLICATE_PAYMENT_SUBMISSION.getErrorDesc()
            );
        }

        // Step 3: Perform payment-specific processing.
        // Direct debit generates PAIN.008; card does not.
        PaymentProcessingResult processingResult =
                processPaymentSpecific(preparedPayment, environment);

        // Step 4: Save all database records in one transaction.
        try {
            paymentWorkflowTransaction.savePayment(
                    preparedPayment,
                    () -> afterPaymentSaved(
                            preparedPayment,
                            processingResult
                    )
            );

        } catch (DuplicateKeyException exception) {

            log.warn(
                    "Duplicate key encountered while saving payment. paymentId={}",
                    preparedPayment.getPaymentId()
            );

            // The transaction has rolled back before this lookup.
            Optional<T> duplicatePayment =
                    handleDuplicateOnSave(preparedPayment);

            if (duplicatePayment.isPresent()) {
                return duplicatePayment.get();
            }

            throw exception;
        }

        return preparedPayment;
    }
}
