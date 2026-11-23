package com.neo.payments.hub.business.service;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.model.payment.PaymentRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentStatusUpdateTransactionService {

    private final PaymentRepository paymentRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatus(
            String paymentId,
            PaymentStatus requestedStatus) {

        PaymentRecord paymentRecord = paymentRepository.findRecordByPaymentId(paymentId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Payment not found: " + paymentId
                ));

        PaymentStatus currentStatus = paymentRecord.paymentStatus();

        if (currentStatus == requestedStatus) {
            return;
        }

        validateTransition(paymentId, currentStatus, requestedStatus);

        int updatedRows = paymentRepository.updateStatus(
                paymentId,
                currentStatus,
                requestedStatus
        );

        if (updatedRows == 0) {
            throw new IllegalStateException(
                    "Payment status was changed concurrently. paymentId=" + paymentId
            );
        }
    }

    private void validateTransition(
            String paymentId,
            PaymentStatus currentStatus,
            PaymentStatus requestedStatus) {

        boolean allowed = switch (currentStatus) {

            case RECEIVED ->
                    requestedStatus == PaymentStatus.XML_GENERATED;

            case XML_GENERATED ->
                    requestedStatus == PaymentStatus.ACCEPTED
                            || requestedStatus == PaymentStatus.REJECTED;

            case ACCEPTED ->
                    requestedStatus == PaymentStatus.COMPLETED
                            || requestedStatus == PaymentStatus.REJECTED;

            case REJECTED, COMPLETED -> false;

            default -> false;
        };

        if (!allowed) {
            throw new IllegalStateException(
                    "Invalid payment status transition. paymentId="
                            + paymentId
                            + ", currentStatus="
                            + currentStatus
                            + ", requestedStatus="
                            + requestedStatus
            );
        }
    }
}