package ru.newstracker.scrapper.news.producer;

import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.kafka.KafkaWriter;
import ru.newstracker.scrapper.kafka.Topics;
import ru.newstracker.scrapper.news.application.ArticlePublisher;
import ru.newstracker.scrapper.news.domain.ArticleEvent;

@Component
public record NewsProducer(KafkaWriter writer) implements ArticlePublisher {
    public void publish(ArticleEvent event) {
        writer.send(
                Topics.NEWS,
                event.ticker() == null ? event.id().toString() : event.ticker(),
                event);
    }
}
