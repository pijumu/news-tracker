package ru.newstracker.analyzer.news.application;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.news.domain.*;
import ru.newstracker.analyzer.news.storage.*;
import ru.newstracker.analyzer.support.DatabaseRetry;

@Service
public class NewsService {
    private final ArticleRepository articles;
    private final NewsFeed feed;
    private final StoryRepository stories;
    private final DatabaseRetry retry;
    private final MeterRegistry metrics;

    public NewsService(
            ArticleRepository articles,
            NewsFeed feed,
            StoryRepository stories,
            DatabaseRetry retry,
            MeterRegistry metrics) {
        this.articles = articles;
        this.feed = feed;
        this.stories = stories;
        this.retry = retry;
        this.metrics = metrics;
    }

    @Transactional
    public void receive(ArticleEvent event) {
        stories.add(event, Story.priority(event));
        if (event.ticker() != null) associate(event, "DIRECT");
    }

    @Transactional
    public void apply(Story story, Relevance answer, int threshold) {
        if (!stories.complete(story, answer, threshold)) return;
        for (var ticker : answer.related(threshold))
            if (!story.mentions().contains(ticker)) associate(story.assign(ticker), "MODEL");
    }

    private void associate(ArticleEvent event, String origin) {
        var category = Category.classify(event.title());
        boolean created = articles.insert(event, category, origin);
        metrics.counter(
                        "analyzer.articles",
                        "status",
                        created ? "PENDING" : "DUPLICATE",
                        "ticker",
                        event.ticker().name())
                .increment();
        if (created)
            metrics.counter("analyzer.categories", "category", category.name()).increment();
    }

    public void classifyBacklog() {
        for (var item : articles.unclassified())
            articles.classify(item.id(), Category.classify(item.title()));
    }

    public List<Item> list(Company ticker, Filter filter, UUID before) {
        return retry.call(() -> feed.list(ticker, filter, before));
    }

    public void save(UUID id) {
        retry.run(() -> feed.save(id));
    }

    public void remove(UUID id) {
        retry.run(() -> feed.remove(id));
    }
}
