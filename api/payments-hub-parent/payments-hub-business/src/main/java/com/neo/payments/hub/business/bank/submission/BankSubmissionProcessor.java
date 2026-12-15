
package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.business.bank.submission.validation.Pain008SubmissionValidator;
import com.neo.payments.hub.contract.submission.BankSubmissionResponse;
import com.neo.payments.hub.model.submission.BankSubmission;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

@Service
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionProcessor {

    private final BankSubmissionClient bankSubmissionClient;
    private final BankSubmissionStatusService bankSubmissionStatusService;

    public void submit(BankSubmission submission) {

        Pain008SubmissionValidator.validate(submission);

        BankSubmissionResponse response;

        try {
            response = bankSubmissionClient.submit(
                    submission.paymentId(),
                    submission.pain008Xml(),
                    submission.idempotencyKey()
            );

        } catch (HttpClientErrorException exception) {

            // HTTP 4xx: inspect the bank response before deciding
            // whether the submission was definitively rejected.
            bankSubmissionStatusService.markRejected(
                    submission,
                    exception.getResponseBodyAsString()
            );

            throw exception;

        } catch (HttpServerErrorException | ResourceAccessException exception) {

            // HTTP 5xx or communication failure:
            // the bank outcome might be uncertain.
            bankSubmissionStatusService.markPendingConfirmation(
                    submission,
                    exception.getMessage()
            );

            throw exception;
        }

        bankSubmissionStatusService.updateSubmissionResult(submission, response);

        if (response.accepted()) {
            log.info("Bank submission accepted. paymentId={}", submission.paymentId());
        } else {
            log.warn("Bank submission rejected. paymentId={}}", submission.paymentId());
        }
    }
}
