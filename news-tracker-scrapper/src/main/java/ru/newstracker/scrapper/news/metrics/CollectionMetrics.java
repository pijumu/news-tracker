package ru.newstracker.scrapper.news.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.storage.CollectionCounts;

@Component
class CollectionMetrics {
    private final CollectionCounts source;
    private volatile CollectionCounts.Counts counts = new CollectionCounts.Counts(0, 0, 0);

    CollectionMetrics(CollectionCounts source, MeterRegistry registry) {
        this.source = source;
        registry.gauge("scrapper.delivery.pending", this, m -> m.counts.pending());
        registry.gauge("scrapper.delivery.quarantined", this, m -> m.counts.quarantine());
        registry.gauge("scrapper.unresolved.gaps", this, m -> m.counts.gaps());
    }

    @Scheduled(fixedDelay = 15000)
    void update() {
        counts = source.load();
    }
}
