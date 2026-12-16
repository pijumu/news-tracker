package ru.newstracker.analyzer.kafka;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;
import tools.jackson.core.JacksonException;

@Configuration
class KafkaFailurePolicy {
    @Bean
    DefaultErrorHandler kafkaErrors(KafkaTemplate<String, String> kafka) {
        // A poison record must be acknowledged by the rejection topic before advancing its offset.
        var rejected =
                new DeadLetterPublishingRecoverer(
                        kafka,
                        (record, error) ->
                                new TopicPartition("market.rejected.v1", record.partition()));
        rejected.setFailIfSendResultIsError(true);
        // Keep retrying a transient database failure through a Patroni election.
        var handler =
                new DefaultErrorHandler(
                        rejected, new FixedBackOff(2000L, FixedBackOff.UNLIMITED_ATTEMPTS));
        handler.addNotRetryableExceptions(
                IllegalArgumentException.class,
                DataIntegrityViolationException.class,
                JacksonException.class);
        return handler;
    }
}
