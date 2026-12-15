
package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.contract.payment.PaymentStatus;
import com.neo.payments.hub.contract.submission.BankSubmissionResponse;
import com.neo.payments.hub.model.submission.BankSubmission;
import com.neo.payments.hub.model.submission.BankSubmissionStatus;
import com.neo.payments.hub.persistence.payment.PaymentRepository;
import com.neo.payments.hub.persistence.submission.BankSubmissionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BankSubmissionStatusService {

    private final BankSubmissionRepository bankSubmissionRepository;
    private final PaymentRepository paymentRepository;

    /**
     * Called when the bank definitively rejects the submission.
     */
    @Transactional
    public void markRejected(
            BankSubmission submission,
            String errorMessage) {

        bankSubmissionRepository.updateSubmissionResult(
                submission.submissionId(),
                BankSubmissionStatus.REJECTED,
                null,
                errorMessage
        );

        paymentRepository.updatePaymentStatus(
                submission.paymentId(),
                PaymentStatus.SUBMISSION_FAILED
        );
    }
    /**
     * Called when the bank request was sent but no definitive response
     * was received, for example, because of a timeout.
     */
    @Transactional
    public void markPendingConfirmation(
            BankSubmission submission,
            String errorMessage) {

        bankSubmissionRepository.updateSubmissionResult(
                submission.submissionId(),
                BankSubmissionStatus.PENDING_CONFIRMATION,
                null,
                errorMessage
        );

        paymentRepository.updatePaymentStatus(
                submission.paymentId(),
                PaymentStatus.PENDING_CONFIRMATION
        );
    }

    /**
     * Called after receiving a definitive response from the bank.
     */
    @Transactional
    public void updateSubmissionResult(
            BankSubmission submission,
            BankSubmissionResponse response) {

        BankSubmissionStatus submissionStatus =
                response.accepted() ? BankSubmissionStatus.ACCEPTED : BankSubmissionStatus.REJECTED;

        PaymentStatus paymentStatus =
                response.accepted()
                        ? PaymentStatus.SUBMITTED
                        : PaymentStatus.SUBMISSION_FAILED;

        bankSubmissionRepository.updateSubmissionResult(
                submission.submissionId(),
                submissionStatus,
                response.providerReference(),
                response.responseMessage()
        );

        paymentRepository.updatePaymentStatus(
                submission.paymentId(),
                paymentStatus
        );
    }
}
