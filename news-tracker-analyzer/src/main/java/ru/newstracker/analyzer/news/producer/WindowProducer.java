package ru.newstracker.analyzer.news.producer;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.news.application.WindowPublisher;
import ru.newstracker.analyzer.news.domain.WindowRequest;
import tools.jackson.databind.ObjectMapper;

@Component
class WindowProducer implements WindowPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    WindowProducer(KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.kafka = kafka;
        this.json = json;
    }

    @Override
    public void publish(WindowRequest request) {
        try {
            kafka.send(
                            "market.window-requests.v1",
                            request.articleId().toString(),
                            json.writeValueAsString(request))
                    .get(32, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Window publication interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Window publication failed", e);
        }
    }
}
