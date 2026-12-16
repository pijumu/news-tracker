package ru.newstracker.scrapper.news.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.newstracker.scrapper.news.domain.ArticleEvent;
import ru.newstracker.scrapper.news.domain.FeedProgress;

public interface Outbox {
    Optional<Instant> checkedThrough(String source);

    void enqueue(List<ArticleEvent> events);

    void stage(FeedProgress progress, List<ArticleEvent> events);

    List<ArticleEvent> pending();

    void acknowledge(UUID id);

    void retry(UUID id);
}
