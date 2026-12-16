package ru.newstracker.scrapper.reports.application;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.*;
import org.springframework.stereotype.Service;

@Service
public class ReportCollection {
    private static final Logger log = LoggerFactory.getLogger(ReportCollection.class);
    private final ReportCursor cursor;
    private final ReportInbox inbox;
    private final ReportPublisher publisher;
    private final MeterRegistry metrics;

    public ReportCollection(
            ReportCursor cursor,
            ReportInbox inbox,
            ReportPublisher publisher,
            MeterRegistry metrics) {
        this.cursor = cursor;
        this.inbox = inbox;
        this.publisher = publisher;
        this.metrics = metrics;
    }

    public void collect() {
        for (var file : inbox.files())
            try {
                var input = inbox.read(file);
                if (cursor.seen(file, input.hash())) continue;
                var report = input.parse().get();
                if (!file.equals(report.key() + ".json"))
                    throw new IllegalArgumentException(
                            "Expected filename " + report.key() + ".json");
                publisher.publish(report);
                cursor.acknowledge(file, input.hash());
                metrics.counter("scrapper.reports", "status", "PUBLISHED").increment();
            } catch (RuntimeException e) {
                metrics.counter("scrapper.reports", "status", "ERROR").increment();
                log.warn("Report {} not acknowledged: {}", file, e.getMessage());
            }
    }
}
