package ru.newstracker.analyzer.market.job;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.application.ReportService;

@Component
record ReportInitializer(ReportService service) implements ApplicationRunner {
    public void run(ApplicationArguments args) {
        service.initialize();
    }
}
