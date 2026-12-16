package ru.newstracker.analyzer.review.job;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.function.BooleanSupplier;
import org.slf4j.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.application.ReportService;
import ru.newstracker.analyzer.news.application.StoryReviewService;

@Component
public class ModelJob {
    private static final Logger log = LoggerFactory.getLogger(ModelJob.class);
    private final ReportService reports;
    private final StoryReviewService news;
    private final MeterRegistry metrics;

    public ModelJob(ReportService reports, StoryReviewService news, MeterRegistry metrics) {
        this.reports = reports;
        this.news = news;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${llm.delay:PT2S}", initialDelay = 4000)
    public void tick() {
        review("news", news::review);
        review("report", reports::review);
    }

    private void review(String kind, BooleanSupplier action) {
        var start = System.nanoTime();
        try {
            if (!action.getAsBoolean()) return;
            metrics.counter("analyzer.model", "kind", kind, "status", "SUCCESS").increment();
        } catch (RuntimeException failure) {
            metrics.counter("analyzer.model", "kind", kind, "status", "RETRY").increment();
            log.warn("Retrying {} review later ({})", kind, failure.getClass().getSimpleName());
        }
        metrics.timer("analyzer.model.duration", "kind", kind)
                .record(System.nanoTime() - start, java.util.concurrent.TimeUnit.NANOSECONDS);
    }
}
