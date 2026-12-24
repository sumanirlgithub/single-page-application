
package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.model.submission.BankSubmission;
import com.neo.payments.hub.persistence.submission.BankSubmissionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionScheduler {

    private final BankSubmissionRepository bankSubmissionRepository;
    private final BankSubmissionProcessor bankSubmissionProcessor;

    @Value("${bank-submission.worker.batch-size:10}")
    private int batchSize;

    @Value("${bank-submission.worker.lease-seconds:600}")
    private long leaseSeconds;

    @Scheduled(fixedDelayString = "${bank-submission.worker.poll-interval:5000}")
    public void processPendingSubmissions() {

        String claimToken = UUID.randomUUID().toString();

        List<BankSubmission> submissions =
                bankSubmissionRepository.claimPendingSubmissions(
                        batchSize,
                        claimToken,
                        Duration.ofSeconds(leaseSeconds)
                );

        if (submissions.isEmpty()) {
            return;
        }

        log.info(
                "event=BANK_SUBMISSIONS_CLAIMED count={}",
                submissions.size()
        );

        for (BankSubmission submission : submissions) {
            try {
                String correlationId = submission.correlationId();

                if (correlationId != null && !correlationId.isBlank()) {
                    MDC.put("correlationId", correlationId);
                } else {
                    MDC.remove("correlationId");
                }

                log.info(
                        "event=BANK_SUBMISSION_PROCESSING_STARTED submissionId={} paymentId={}",
                        submission.submissionId(),
                        submission.paymentId()
                );

                bankSubmissionProcessor.submit(submission, claimToken);

            } catch (Exception ex) {
                log.error(
                        "event=BANK_SUBMISSION_PROCESSING_FAILED submissionId={} paymentId={}",
                        submission.submissionId(),
                        submission.paymentId(),
                        ex
                );
            } finally {
                MDC.remove("correlationId");
            }
        }
    }
}
