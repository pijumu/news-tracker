package ru.newstracker.analyzer.market.consumer;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.application.ReportService;
import ru.newstracker.analyzer.market.domain.FinancialReport;
import tools.jackson.databind.ObjectMapper;

@Component
record ReportConsumer(ReportService service, ObjectMapper json) {
    @KafkaListener(topics = "market.reports.v1")
    void accept(String payload) {
        service.receive(json.readValue(payload, FinancialReport.class));
    }
}
