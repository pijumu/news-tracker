package ru.newstracker.analyzer.review.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.review.storage.ReviewCounts;

@Component
class ReviewMetrics {
    private final ReviewCounts source;
    private volatile ReviewCounts.Counts counts = new ReviewCounts.Counts(0, 0, 0, 0, 0);

    ReviewMetrics(ReviewCounts source, MeterRegistry registry) {
        this.source = source;
        registry.gauge("analyzer.reviewed.news", this, m -> m.counts.reviewed());
        registry.gauge("analyzer.reviewed.reports", this, m -> m.counts.reports());
        registry.gauge("analyzer.waiting.news", this, m -> m.counts.waiting());
        registry.gauge("analyzer.waiting.reports", this, m -> m.counts.pendingReports());
        registry.gauge("analyzer.indirect.articles", this, m -> m.counts.indirect());
    }

    @Scheduled(fixedDelay = 15000)
    void update() {
        counts = source.load();
    }
}
