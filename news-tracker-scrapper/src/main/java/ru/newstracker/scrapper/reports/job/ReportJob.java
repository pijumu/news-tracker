package ru.newstracker.scrapper.reports.job;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.reports.application.ReportCollection;

@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "tracker.reports")
@Component
record ReportJob(ReportCollection collection) {
    @Scheduled(fixedDelayString = "${tracker.report-delay:PT1M}")
    public void collect() {
        collection.collect();
    }
}
