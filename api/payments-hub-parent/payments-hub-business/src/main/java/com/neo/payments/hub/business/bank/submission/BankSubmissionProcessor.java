package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.business.bank.submission.BankSubmissionClient;
import com.neo.payments.hub.business.bank.submission.BankSubmissionStatusService;
import com.neo.payments.hub.contract.submission.BankSubmissionResponse;
import com.neo.payments.hub.persistence.submission.BankSubmissionRepository;
import com.neo.payments.hub.model.submission.BankSubmission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionProcessor {

    private final BankSubmissionClient bankSubmissionClient;
    private final BankSubmissionStatusService bankSubmissionStatusService;

    public void submit(BankSubmission submission, String claimToken) {

        try {

            log.info(
                    "event=BANK_SUBMISSION_REQUEST_STARTED paymentId={} submissionId={}",
                    submission.paymentId(),
                    submission.submissionId()
            );

            BankSubmissionResponse response = bankSubmissionClient.submit(
                    submission.paymentId(),
                    submission.pain008Xml(),
                    submission.idempotencyKey()
            );

            log.info(
                    "event=BANK_SUBMISSION_RESPONSE_RECEIVED paymentId={} submissionId={}",
                    submission.paymentId(),
                    submission.submissionId()
            );

            bankSubmissionStatusService.updateSubmissionResult(
                    submission,
                    claimToken,
                    response.accepted() ? "ACCEPTED" : "REJECTED",
                    response.providerReference(),
                    response.responseMessage()
            );

            log.info(
                    "event=BANK_SUBMISSION_RESPONSE_UPDATED paymentId={} submissionId={}",
                    submission.paymentId(),
                    submission.submissionId()
            );


        } catch (Exception ex) {

            bankSubmissionStatusService.updateSubmissionResult(
                    submission,
                    claimToken,
                    "PENDING_CONFIRMATION",
                    null,
                    ex.getMessage()
            );
        }
    }
}