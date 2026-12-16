package ru.newstracker.scrapper.candles.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.candles.application.CandleService;
import ru.newstracker.scrapper.candles.domain.WindowRequest;
import ru.newstracker.scrapper.kafka.Topics;
import tools.jackson.databind.ObjectMapper;

@Component
public class WindowConsumer {
    private final CandleService service;
    private final ObjectMapper json;

    public WindowConsumer(CandleService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @KafkaListener(topics = Topics.WINDOWS, concurrency = "2")
    public void accept(String payload) {
        service.window(json.readValue(payload, WindowRequest.class));
    }
}
