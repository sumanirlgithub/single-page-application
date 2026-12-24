package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.contract.submission.BankSubmissionRequestedEvent;
import com.neo.payments.hub.model.submission.BankSubmissionOutboxEvent;
import com.neo.payments.hub.persistence.submission.BankSubmissionOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionOutboxPublisher {

    private final BankSubmissionOutboxRepository outboxRepository;

    private final KafkaTemplate<String, BankSubmissionRequestedEvent>
            kafkaTemplate;

    @Value("${bank-submission.kafka.topic}")
    private String topic;

    @Value("${bank-submission.outbox.batch-size:10}")
    private int batchSize;

    @Value("${bank-submission.outbox.lease-seconds:600}")
    private long leaseSeconds;

    @Value("${bank-submission.outbox.retry-delay:30000}")
    private long retryDelay;

    @Scheduled(fixedDelayString = "${bank-submission.outbox.poll-interval:5000}")
    public void publishPendingEvents() {

        String claimToken = UUID.randomUUID().toString();

        // Each event can take up to 30 seconds to publish.
        // Keep the claim valid for the maximum expected batch duration.
        long effectiveLeaseSeconds = Math.max(
                leaseSeconds,
                (batchSize * 30L) + 60L
        );

        List<BankSubmissionOutboxEvent> events =
                outboxRepository.claimPendingEvents(
                        batchSize,
                        claimToken,
                        Duration.ofSeconds(effectiveLeaseSeconds)
                );

        if (events.isEmpty()) {
            return;
        }

        log.info(
                "Claimed {} bank submission outbox events",
                events.size()
        );

        for (BankSubmissionOutboxEvent outboxEvent : events) {
            publishEvent(outboxEvent, claimToken);
        }
    }

    private void publishEvent(
            BankSubmissionOutboxEvent outboxEvent,
            String claimToken) {

        try {
            BankSubmissionRequestedEvent event =
                    new BankSubmissionRequestedEvent(
                            outboxEvent.correlationId(),
                            outboxEvent.outboxId(),
                            outboxEvent.paymentId(),
                            outboxEvent.pain008Xml(),
                            outboxEvent.paymentId()
                    );

            kafkaTemplate.send(
                    topic,
                    outboxEvent.paymentId(),
                    event
            ).get(30, TimeUnit.SECONDS);

            int updatedRows = outboxRepository.markAsPublished(
                    outboxEvent.outboxId(),
                    claimToken
            );

            if (updatedRows == 0) {
                log.warn(
                        "Outbox event was published but its claim was no longer owned. outboxId={}",
                        outboxEvent.outboxId()
                );
                return;
            }

            log.info(
                    "Bank submission event published. outboxId={}, paymentId={}",
                    outboxEvent.outboxId(),
                    outboxEvent.paymentId()
            );

        } catch (Exception ex) {

            int updatedRows = outboxRepository.incrementRetryCount(
                    outboxEvent.outboxId(),
                    claimToken,
                    retryDelay
            );

            log.error(
                    "Failed to publish bank submission event. outboxId={}, paymentId={}, claimReleased={}",
                    outboxEvent.outboxId(),
                    outboxEvent.paymentId(),
                    updatedRows > 0,
                    ex
            );
        }
    }
}