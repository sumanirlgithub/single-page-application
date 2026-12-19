
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.model.payment.Payment;
import com.neo.payments.hub.persistence.payment.PaymentRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Database uniqueness - Because the duplicate check happens outside the transaction, two concurrent requests could both pass the initial check.
 * You must have a unique database constraint on TX_ORIGIN_SYSTEM_REF (assuming it is mandatory and represents your business duplicate key).
 * The database constraint is the final protection against concurrent duplicate submissions.

 * All repositories must participate in the same transaction
 * PaymentRepository, PaymentDocumentRepository, BankSubmissionOutboxRepository and your payment details repository must use the same DataSource and Spring transaction manager.
 * Do not put REQUIRES_NEW on any of these save methods. Otherwise, a detail or outbox record could commit even if the main payment transaction rolls back.
 */
@Service
@RequiredArgsConstructor
public class PaymentWorkflowTransaction {

    private final PaymentRepository paymentRepository;

    /**
     * Saves the common payment record and its payment-specific data
     * within the same database transaction.
     */
    @Transactional(rollbackFor = Exception.class)
    public void savePayment(
            Payment payment,
            Runnable savePaymentSpecificData) {

        paymentRepository.storePayment(payment);

        // Executes payment-specific database writes in this transaction.
        savePaymentSpecificData.run();
    }
}
