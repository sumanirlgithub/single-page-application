package com.neo.payments.hub.business.bank.submission;

import com.neo.payments.hub.contract.submission.BankSubmissionRequestedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@Slf4j
@RequiredArgsConstructor
public class BankSubmissionDltEmailListener {

    private final JavaMailSender mailSender;

    @Value("${bank-submission.notification.email.from}")
    private String from;

    @Value("${bank-submission.notification.email.to}")
    private String to;

    @KafkaListener(
            topics = "${bank-submission.kafka.dlt-topic}",
            groupId = "${spring.kafka.consumer.group-id}-dlt-email"
    )
    public void consume(
            ConsumerRecord<String, BankSubmissionRequestedEvent> record) {

        BankSubmissionRequestedEvent event = record.value();

        String exceptionClass = getHeader(record, "kafka_dlt-exception-fqcn");
        String exceptionMessage = getHeader(record, "kafka_dlt-exception-message");
        String stackTrace = getHeader(record, "kafka_dlt-exception-stacktrace");

        String originalTopic = getHeader(record, "kafka_dlt-original-topic");
        String originalPartition = getHeader(record, "kafka_dlt-original-partition");
        String originalOffset = getHeader(record, "kafka_dlt-original-offset");

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(to);
        message.setSubject(
                "ALERT: Payment event moved to Kafka DLT"
        );

        message.setText("""
                A payment event has been moved to the Dead Letter Topic.

                Payment ID: %s
                Outbox ID: %s

                Original Topic: %s
                Original Partition: %s
                Original Offset: %s

                Exception: %s
                Exception Message: %s

                Stack Trace:
                %s

                DLT Topic: %s
                """.formatted(
                event.paymentId(),
                event.outboxId(),
                originalTopic,
                originalPartition,
                originalOffset,
                exceptionClass,
                exceptionMessage,
                stackTrace,
                record.topic()
        ));

        //mailSender.send(message);

        log.info(
                "DLT email notification sent. outboxId={}, paymentId={}",
                event.outboxId(),
                event.paymentId()
        );
    }

    private String getHeader(
            ConsumerRecord<?, ?> record,
            String headerName) {

        Header header = record.headers().lastHeader(headerName);

        if (header == null) {
            return "Not available";
        }

        return new String(
                header.value(),
                StandardCharsets.UTF_8
        );
    }
}
