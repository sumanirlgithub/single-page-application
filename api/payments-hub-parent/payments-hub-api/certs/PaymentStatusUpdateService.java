package com.neo.payments.hub.business.payment.status.pain002;

import com.neo.payments.hub.business.payment.status.PaymentLifecycleStatusService;
import com.neo.payments.hub.contract.payment.status.PaymentStatusChangeOutcome;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PaymentStatusUpdateService {

    private final PaymentLifecycleStatusService paymentLifecycleStatusService;

    public void updateStatus(
            TransactionStatus transactionStatus) {

        String paymentId = transactionStatus.paymentId();

        String paymentStatus = mapPaymentStatus(
                transactionStatus.transactionStatus()
        );

        PaymentStatusChangeOutcome outcome =
                paymentLifecycleStatusService.updateStatus(
                        paymentId,
                        paymentStatus
                );

        switch (outcome) {
            case UPDATED, ALREADY_AT_TARGET -> {
                return;
            }

            case PAYMENT_NOT_FOUND ->
                    throw new IllegalStateException(
                            "Payment not found: " + paymentId
                    );

            case INVALID_TRANSITION ->
                    throw new IllegalStateException(
                            "Invalid payment status transition for payment: "
                                    + paymentId + ", target status: " + paymentStatus
                    );

            case CONCURRENT_CHANGE ->
                    throw new IllegalStateException(
                            "Concurrent payment status update detected for payment: "
                                    + paymentId
                    );
        }

        throw new IllegalStateException(
                "Unexpected payment status update outcome: " + outcome
        );
    }
    private String mapPaymentStatus(String bankStatus) {

        return switch (bankStatus) {
            case "ACCP", "ACSP" -> "SUBMITTED";
            case "ACSC" -> "COLLECTED";
            case "RJCT" -> "REJECTED";
            case "PDNG" -> "PENDING_CONFIRMATION";

            default -> throw new IllegalArgumentException(
                    "Unsupported PAIN.002 transaction status: " + bankStatus
            );
        };
    }
}