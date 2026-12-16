package com.neo.payments.hub.api.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;

import org.springframework.util.backoff.FixedBackOff;

/**
 * This gives you the following behaviour:
 * Exception	        Behaviour
 * NullPointerException	Immediately publish to DLT
 * IllegalArgumentException	Immediately publish to DLT
 * Database connectivity exception	Retry, then DLT
 * Temporary service exception	Retry, then DLT
 * Other retryable exception	Retry, then DLT
 */
@Configuration
@Slf4j
public class KafkaConsumerErrorConfiguration {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(
            KafkaTemplate<Object, Object> kafkaTemplate) {

        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(
                        kafkaTemplate,
                        (record, exception) ->
                                new TopicPartition(
                                        record.topic() + ".DLT",
                                        record.partition()
                                )
                );

        recoverer.setFailIfSendResultIsError(true);

        DefaultErrorHandler errorHandler =
                new DefaultErrorHandler(
                        recoverer,
                        new FixedBackOff(1000L, 2L) // 1 second between retries, Retry 2 times after the initial attempt
                );

        // Non-transient errors: send directly to DLT.
        errorHandler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                NullPointerException.class
        );

        // Include exception information in DLT headers.
        recoverer.setAppendOriginalHeaders(true);
        recoverer.setStripPreviousExceptionHeaders(false);

        errorHandler.setRetryListeners((record, ex, deliveryAttempt) -> {
            log.error(
                    "Kafka message processing failed. topic={}, partition={}, offset={}, attempt={}",
                    record.topic(),
                    record.partition(),
                    record.offset(),
                    deliveryAttempt,
                    ex
            );
        });

        return errorHandler;
    }
}