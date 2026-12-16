package ru.newstracker.analyzer.market.metrics;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.market.storage.CandleRepository;
import ru.newstracker.analyzer.support.Inventory;

@Component
class HistoryMetrics {
    private final Inventory<Company> sizes;
    private final CandleRepository history;

    HistoryMetrics(MeterRegistry registry, CandleRepository history) {
        this.history = history;
        sizes = new Inventory<>(registry, "analyzer.history.size", "ticker", Company.class);
    }

    @Scheduled(fixedDelay = 30000)
    void update() {
        sizes.refresh(history.sizes());
    }
}
