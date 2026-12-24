
package com.neo.payments.hub.business.service;

import com.neo.payments.hub.business.payment.status.PaymentLifecycleStatusService;
import com.neo.payments.hub.business.payment.status.pain002.TransactionStatus;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.BulkPaymentStatusUpdateResponse;
import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.contract.payment.PaymentStatusUpdateRequest;
import com.neo.payments.hub.contract.payment.PaymentStatusUpdateResult;
import com.neo.payments.hub.contract.payment.status.PaymentStatusChangeOutcome;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentStatusUpdateService {

    private final PaymentLifecycleStatusService paymentLifecycleStatusService;

    /**
     * Updates payment statuses in bulk.
     *
     * Each payment is updated independently, allowing partial success
     * when one or more payment updates fail.
     *
     * @param request bulk payment status update request
     * @return individual payment update results and summary counts
     */
    public BulkPaymentStatusUpdateResponse updatePaymentStatuses(
            BulkPaymentStatusUpdateRequest request) {

        List<PaymentStatusUpdateResult> results = new ArrayList<>();
        Set<String> paymentIds = new HashSet<>();

        for (PaymentStatusUpdateRequest payment : request.payments()) {

            String paymentId = payment.paymentId();

            if (!paymentIds.add(paymentId)) {
                results.add(new PaymentStatusUpdateResult(
                        paymentId,
                        false,
                        "Duplicate paymentId in request"
                ));
                continue;
            }

            try {
                PaymentStatusChangeOutcome outcome =
                        paymentLifecycleStatusService.updateStatus(
                                paymentId,
                                payment.paymentStatus()
                        );

                results.add(toResult(paymentId, outcome));

            } catch (RuntimeException exception) {

                log.error(
                        "event=PAYMENT_STATUS_UPDATE_FAILED paymentId={}",
                        paymentId,
                        exception
                );

                results.add(new PaymentStatusUpdateResult(
                        paymentId,
                        false,
                        "Payment status update failed"
                ));
            }
        }

        long successCount = results.stream()
                .filter(PaymentStatusUpdateResult::success)
                .count();

        return new BulkPaymentStatusUpdateResponse(
                results.size(),
                (int) successCount,
                results.size() - (int) successCount,
                results
        );
    }

    /**
     * Updates a payment status using the status received from a PAIN.002 file.
     *
     * Maps the bank transaction status to the internal payment lifecycle
     * status and delegates the update to PaymentLifecycleStatusService.
     *
     * @param transactionStatus transaction status parsed from PAIN.002
     */
    public void updateStatus(TransactionStatus transactionStatus) {

        String paymentId = transactionStatus.paymentId();

        PaymentStatus paymentStatus = mapPaymentStatus(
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
                            "Invalid payment status transition. paymentId="
                                    + paymentId
                                    + ", targetStatus=" + paymentStatus
                    );

            case CONCURRENT_CHANGE ->
                    throw new IllegalStateException(
                            "Concurrent payment status update detected. paymentId="
                                    + paymentId
                    );
        }
    }

    /**
     * Converts a payment lifecycle outcome into an API response result.
     *
     * @param paymentId payment identifier
     * @param outcome lifecycle update outcome
     * @return payment status update result
     */
    private PaymentStatusUpdateResult toResult(
            String paymentId,
            PaymentStatusChangeOutcome outcome) {

        return switch (outcome) {

            case UPDATED -> new PaymentStatusUpdateResult(
                    paymentId,
                    true,
                    "Payment status updated successfully"
            );

            case ALREADY_AT_TARGET -> new PaymentStatusUpdateResult(
                    paymentId,
                    true,
                    "Payment already has the requested status"
            );

            case PAYMENT_NOT_FOUND -> new PaymentStatusUpdateResult(
                    paymentId,
                    false,
                    "Payment not found"
            );

            case INVALID_TRANSITION -> new PaymentStatusUpdateResult(
                    paymentId,
                    false,
                    "Invalid payment status transition"
            );

            case CONCURRENT_CHANGE -> new PaymentStatusUpdateResult(
                    paymentId,
                    false,
                    "Payment status was changed concurrently"
            );
        };
    }

    /**
     * Maps ISO 20022 PAIN.002 transaction status codes to internal
     * payment lifecycle statuses.
     *
     * @param bankStatus ISO 20022 transaction status code
     * @return corresponding internal payment status
     */
    private PaymentStatus mapPaymentStatus(String bankStatus) {

        return switch (bankStatus) {

            case "ACCP", "ACSP" -> PaymentStatus.SUBMITTED;

            case "ACSC" -> PaymentStatus.COLLECTED;

            case "RJCT" -> PaymentStatus.REJECTED;

            case "PDNG" -> PaymentStatus.PENDING_CONFIRMATION;

            default -> throw new IllegalArgumentException(
                    "Unsupported PAIN.002 transaction status: " + bankStatus
            );
        };
    }
}
