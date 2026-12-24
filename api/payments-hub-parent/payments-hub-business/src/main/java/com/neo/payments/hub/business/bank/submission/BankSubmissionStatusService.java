package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.contract.payment.status.PaymentStatusChangeOutcome;
import com.neo.payments.hub.business.payment.status.PaymentLifecycleStatusService;
import com.neo.payments.hub.model.submission.BankSubmission;
import com.neo.payments.hub.persistence.submission.BankSubmissionRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BankSubmissionStatusService {

    private final BankSubmissionRepository bankSubmissionRepository;
    private final PaymentLifecycleStatusService paymentLifecycleStatusService;

    @Transactional(rollbackFor = Exception.class)
    public void updateSubmissionResult(
            BankSubmission submission,
            String claimToken,
            String submissionStatus,
            String providerReference,
            String responseMessage) {

        int updatedRows = bankSubmissionRepository.updateSubmissionResult(
                submission.submissionId(),
                claimToken,
                submissionStatus,
                providerReference,
                responseMessage
        );

        log.info(
                "event=BANK_SUBMISSION_STATUS_UPDATED submissionId={} updatedRows={}",
                submission.submissionId(),
                updatedRows
        );

        // The worker no longer owns this submission.
        if (updatedRows == 0) {
            log.warn(
                    "event=BANK_SUBMISSION_UPDATE_SKIPPED submissionId={} reason=CLAIM_NOT_OWNED",
                    submission.submissionId()
            );
            return;
        }

        PaymentStatus paymentStatus = mapPaymentStatus(submissionStatus);

        // Some bank submission outcomes do not require a payment status change.
        if (paymentStatus == null) {
            return;
        }

        PaymentStatusChangeOutcome outcome =
                paymentLifecycleStatusService.updateStatus(
                        submission.paymentId(),
                        paymentStatus
                );

        log.info(
                "event=PAYMENT_LIFECYCLE_STATUS_UPDATE paymentId={} targetStatus={} outcome={}",
                submission.paymentId(),
                paymentStatus,
                outcome
        );

        switch (outcome) {
            case UPDATED, ALREADY_AT_TARGET -> {
                // Successful status update.
            }
            case PAYMENT_NOT_FOUND,
                 INVALID_TRANSITION,
                 CONCURRENT_CHANGE -> throw new IllegalStateException(
                    "Failed to update payment lifecycle status. " +
                            "paymentId=" + submission.paymentId() +
                            ", targetStatus=" + paymentStatus +
                            ", outcome=" + outcome
            );
        }
    }

    private PaymentStatus mapPaymentStatus(String submissionStatus) {

        return switch (submissionStatus) {
            case "ACCEPTED" -> PaymentStatus.SUBMITTED;
            case "REJECTED" -> PaymentStatus.REJECTED;
            case "PENDING_CONFIRMATION" -> PaymentStatus.PENDING_CONFIRMATION;
            default -> null;
        };
    }
}