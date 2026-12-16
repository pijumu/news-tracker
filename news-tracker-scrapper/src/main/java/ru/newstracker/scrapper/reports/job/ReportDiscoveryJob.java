package ru.newstracker.scrapper.reports.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.reports.application.ReportDiscovery;

@Component
record ReportDiscoveryJob(ReportDiscovery discovery) {
    @Scheduled(
            initialDelayString = "${tracker.filings.initial-delay:PT10S}",
            fixedDelayString = "${tracker.filings.interval:PT6H}")
    public void run() {
        discovery.collect();
    }
}
