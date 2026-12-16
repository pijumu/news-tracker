package ru.newstracker.analyzer.news.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.news.application.NewsService;
import ru.newstracker.analyzer.news.domain.ArticleEvent;
import tools.jackson.databind.ObjectMapper;

@Component
class ArticleConsumer {
    private final NewsService service;
    private final ObjectMapper json;

    ArticleConsumer(NewsService service, ObjectMapper json) {
        this.service = service;
        this.json = json;
    }

    @KafkaListener(topics = "market.articles.v1")
    void accept(String payload) {
        service.receive(json.readValue(payload, ArticleEvent.class));
    }
}
