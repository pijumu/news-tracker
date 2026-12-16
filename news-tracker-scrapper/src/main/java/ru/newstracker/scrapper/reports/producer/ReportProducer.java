package ru.newstracker.scrapper.reports.producer;

import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.kafka.*;
import ru.newstracker.scrapper.reports.application.ReportPublisher;
import ru.newstracker.scrapper.reports.domain.ReportEvent;

@Component
record ReportProducer(KafkaWriter writer) implements ReportPublisher {
    public void publish(ReportEvent report) {
        writer.send(Topics.REPORTS, report.key(), report);
    }
}
