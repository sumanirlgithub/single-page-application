package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.contract.submission.BankSubmissionRequestedEvent;
import com.neo.payments.hub.persistence.submission.KafkaInboxRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionConsumer {

    private static final String EVENT_TYPE = "BANK_SUBMISSION_REQUESTED";

    private final KafkaInboxRepository kafkaInboxRepository;
    private final BankSubmissionService bankSubmissionService;

    @KafkaListener(
            topics = "${bank-submission.kafka.topic}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    @Transactional(rollbackFor = Exception.class)
    public void consume(BankSubmissionRequestedEvent event) {
        event = null;
        if (event == null || event.outboxId() == null) {
            throw new IllegalArgumentException(
                    "Invalid bank submission event");
        }

        boolean firstProcessing =
                kafkaInboxRepository.saveIfNotProcessed(
                        event.outboxId(),
                        EVENT_TYPE
                );

        if (!firstProcessing) {
            log.info(
                    "Duplicate bank submission event ignored. outboxId={}",
                    event.outboxId()
            );
            return;
        }

        bankSubmissionService.accept(event);

        log.info(
                "Bank submission event accepted. outboxId={}, paymentId={}",
                event.outboxId(),
                event.paymentId()
        );
    }
}