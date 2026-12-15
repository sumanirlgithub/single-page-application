package com.neo.payments.hub.business.payment.status.pain002;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PaymentStatusService {

    private final PaymentRepository paymentRepository;

    @Transactional
    public void updatePaymentStatus(
            TransactionStatus transactionStatus) {

        PaymentStatus newStatus = mapPaymentStatus(
                transactionStatus.transactionStatus()
        );

        if (newStatus == null) {
            return;
        }

        String paymentId = transactionStatus.paymentId();

        int updated = paymentRepository.updateStatus(
                paymentId,
                PaymentStatus.SUBMITTED,
                newStatus
        );

        if (updated == 0) {

            updated = paymentRepository.updateStatus(
                    paymentId,
                    PaymentStatus.PENDING_CONFIRMATION,
                    newStatus
            );
        }

        if (updated == 0
                && paymentRepository.findRecordByPaymentId(paymentId).isEmpty()) {

            throw new IllegalArgumentException(
                    "Payment not found for PAIN.002 paymentId: " + paymentId
            );
        }
    }

    private PaymentStatus mapPaymentStatus(String transactionStatus) {

        return switch (transactionStatus) {

            case "ACSC" -> PaymentStatus.COLLECTED;

            case "RJCT" -> PaymentStatus.REJECTED;

            case "ACSP", "ACTC", "ACCP", "PDNG" -> null;

            default -> null;
        };
    }
}