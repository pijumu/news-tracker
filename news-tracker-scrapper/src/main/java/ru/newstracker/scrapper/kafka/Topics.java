package ru.newstracker.scrapper.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class Topics {
    public static final String NEWS = "market.articles.v1";
    public static final String CANDLES = "market.candles.v1";
    public static final String REPORTS = "market.reports.v1";
    public static final String WINDOWS = "market.window-requests.v1";

    @Bean
    KafkaAdmin.NewTopics marketTopics() {
        return new KafkaAdmin.NewTopics(
                topic(NEWS),
                topic(REPORTS),
                topic(CANDLES),
                topic(WINDOWS),
                topic("market.rejected.v1"));
    }

    private static NewTopic topic(String name) {
        return TopicBuilder.name(name)
                .partitions(6)
                .replicas(3)
                .config("min.insync.replicas", "2")
                .build();
    }

    @Bean
    DefaultErrorHandler windowErrors() {
        // PostgreSQL keeps every unfinished window eligible for a later request.
        return new DefaultErrorHandler(new FixedBackOff(1500L, 1));
    }
}
