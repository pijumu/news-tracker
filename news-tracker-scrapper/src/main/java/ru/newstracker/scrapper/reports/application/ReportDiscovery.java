package ru.newstracker.scrapper.reports.application;

import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import ru.newstracker.scrapper.reports.domain.Filing;
import ru.newstracker.scrapper.reports.domain.Filing.*;

@Service
public class ReportDiscovery {
    private static final Logger log = LoggerFactory.getLogger(ReportDiscovery.class);
    private static final String PARSER_VERSION = "v2";
    private final FilingSource source;
    private final ReportCursor cursor;
    private final ReportPublisher publisher;
    private final MeterRegistry metrics;

    public ReportDiscovery(
            FilingSource source,
            ReportCursor cursor,
            ReportPublisher publisher,
            MeterRegistry metrics) {
        this.source = source;
        this.cursor = cursor;
        this.publisher = publisher;
        this.metrics = metrics;
    }

    public void collect() {
        for (var period : java.util.List.of(Period.H1, Period.FY))
            for (var issuer : Issuer.values()) {
                if (Thread.currentThread().isInterrupted()) return;
                try {
                    var latest = source.latest(issuer, period);
                    var outcome = latest.map(this::publish).orElse("MISSING");
                    count(issuer, period, outcome);
                } catch (RuntimeException failure) {
                    count(issuer, period, "ERROR");
                    log.warn("Cannot process {} {}: {}", issuer, period, failure.getMessage());
                }
            }
    }

    private String publish(Filing filing) {
        var key = "disclosure/" + filing.key();
        var revision = PARSER_VERSION + "/" + filing.documentId();
        if (cursor.seen(key, revision)) return "UNCHANGED";
        var event = source.extract(filing);
        if (!filing.key().equals(event.key()))
            throw new IllegalArgumentException("Unexpected reporting period");
        publisher.publish(event);
        cursor.acknowledge(key, revision);
        metrics.counter("scrapper.reports", "status", "PUBLISHED").increment();
        log.info(
                "Published {} from filing {} ({} billion RUB)",
                filing.key(),
                revision,
                event.value().toPlainString());
        return "PUBLISHED";
    }

    private void count(Issuer issuer, Period period, String status) {
        metrics.counter(
                        "scrapper.discovery",
                        "ticker",
                        issuer.name(),
                        "period",
                        period.name(),
                        "status",
                        status)
                .increment();
    }
}
