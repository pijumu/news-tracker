package ru.newstracker.scrapper.kafka;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class KafkaWriter {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    public KafkaWriter(KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    public void send(String topic, String key, Object value) {
        try {
            kafka.send(topic, key, json.writeValueAsString(value)).get(32, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publication interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("No Kafka acknowledgement for " + topic, e);
        }
    }
}
