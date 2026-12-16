package ru.newstracker.scrapper.news.application;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import ru.newstracker.scrapper.news.domain.*;

@Service
public class NewsService {
    private final Outbox outbox;
    private final ArticlePublisher publisher;
    private final MeterRegistry metrics;

    public NewsService(Outbox outbox, ArticlePublisher publisher, MeterRegistry metrics) {
        this.outbox = outbox;
        this.publisher = publisher;
        this.metrics = metrics;
    }

    public Optional<Instant> lastSuccess(String source) {
        return outbox.checkedThrough(source);
    }

    public void stage(FeedProgress progress, List<Article> articles) {
        outbox.stage(progress, events(articles));
    }

    public void enqueue(List<Article> articles) {
        outbox.enqueue(events(articles));
    }

    private List<ArticleEvent> events(List<Article> articles) {
        var events = new ArrayList<ArticleEvent>();
        for (var article : articles) {
            int before = events.size();
            for (var issuer : Issuer.values()) {
                if (issuer.matches(article.title())) events.add(ArticleEvent.of(issuer, article));
            }
            // Unnamed issuers are resolved asynchronously by the model.
            if (before == events.size()) events.add(ArticleEvent.unassigned(article));
        }
        return events;
    }

    public void deliver() {
        for (var event : outbox.pending()) {
            try {
                publisher.publish(event);
                outbox.acknowledge(event.id());
                count(event.source(), "PUBLISHED");
            } catch (RuntimeException failure) {
                count(event.source(), "ERROR");
                outbox.retry(event.id());
            }
        }
    }

    private void count(String source, String status) {
        metrics.counter("scrapper.articles", "source", source, "status", status).increment();
    }
}
