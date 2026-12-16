package ru.newstracker.analyzer.news.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.news.domain.*;
import ru.newstracker.analyzer.news.storage.QueueRepository;
import ru.newstracker.analyzer.support.Inventory;

@Component
class QueueMetrics {
    private final QueueRepository queue;
    private final Inventory<Impact.Status> totals;
    private final Inventory<Category> categories;
    private final AtomicLong age = new AtomicLong();

    QueueMetrics(QueueRepository queue, MeterRegistry registry) {
        this.queue = queue;
        totals = new Inventory<>(registry, "analyzer.inventory", "status", Impact.Status.class);
        categories = new Inventory<>(registry, "analyzer.by.category", "category", Category.class);
        registry.gauge("analyzer.oldest.pending.seconds", age);
    }

    @Scheduled(fixedDelay = 15000)
    void update() {
        totals.refresh(queue.totals());
        categories.refresh(queue.categories());
        age.set(queue.oldest());
    }
}
