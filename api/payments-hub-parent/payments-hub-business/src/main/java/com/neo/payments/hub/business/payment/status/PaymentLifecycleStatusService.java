package com.neo.payments.hub.business.payment.status;

import com.neo.payments.hub.contract.payment.status.PaymentStatusChangeOutcome;
import com.neo.payments.hub.contract.payment.PaymentStatus;

import com.neo.payments.hub.persistence.payment.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentLifecycleStatusService {

    private final PaymentRepository paymentRepository;
    private final PaymentStatusTransitionPolicy transitionPolicy;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentStatusChangeOutcome updateStatus(
            String paymentId,
            PaymentStatus newStatus) {

        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Payment ID must not be null or blank");
        }

        if (newStatus == null) {
            throw new IllegalArgumentException("New payment status must not be null");
        }

        PaymentStatus currentStatus = paymentRepository
                .findPaymentStatus(paymentId)
                .orElse(null);

        if (currentStatus == null) {
            return PaymentStatusChangeOutcome.PAYMENT_NOT_FOUND;
        }

        if (currentStatus == newStatus) {
            return PaymentStatusChangeOutcome.ALREADY_AT_TARGET;
        }

        if (!transitionPolicy.isAllowed(currentStatus, newStatus)) {
            return PaymentStatusChangeOutcome.INVALID_TRANSITION;
        }

        int updatedRows = paymentRepository.updatePaymentStatus(
                paymentId,
                currentStatus,
                newStatus
        );

        if (updatedRows == 1) {
            return PaymentStatusChangeOutcome.UPDATED;
        }

        /*
         * Another process may have changed the payment status
         * between reading and updating the record.
         */
        PaymentStatus latestStatus = paymentRepository
                .findPaymentStatus(paymentId)
                .orElse(null);

        if (latestStatus == null) {
            return PaymentStatusChangeOutcome.PAYMENT_NOT_FOUND;
        }

        if (latestStatus == newStatus) {
            return PaymentStatusChangeOutcome.ALREADY_AT_TARGET;
        }

        return PaymentStatusChangeOutcome.CONCURRENT_CHANGE;
    }
}