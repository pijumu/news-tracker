package ru.newstracker.analyzer.news.application;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import ru.newstracker.analyzer.market.application.PriceService;
import ru.newstracker.analyzer.market.domain.*;
import ru.newstracker.analyzer.news.domain.*;
import ru.newstracker.analyzer.news.storage.ArticleRepository;

@Service
public class ReactionService {
    private final ArticleRepository articles;
    private final PriceService prices;
    private final WindowPublisher windows;
    private final MeterRegistry metrics;

    public ReactionService(
            ArticleRepository articles,
            PriceService prices,
            WindowPublisher windows,
            MeterRegistry metrics) {
        this.articles = articles;
        this.prices = prices;
        this.windows = windows;
        this.metrics = metrics;
    }

    public void requestDue() {
        articles.claim().forEach(windows::publish);
    }

    public void receive(CandleBatch batch) {
        articles.pending(batch.articleId(), batch.ticker())
                .ifPresent(
                        request ->
                                metrics.timer("analyzer.analysis")
                                        .record(() -> measure(request, batch)));
    }

    private void measure(WindowRequest request, CandleBatch batch) {
        var published = LocalDateTime.ofInstant(request.publishedAt(), Company.MOSCOW);
        var asOf = LocalDateTime.ofInstant(batch.asOf(), Company.MOSCOW);
        var baseline =
                prices.previousClose(
                        request.ticker(), Impact.baselineCutoff(published, batch.bars()));
        var result = Impact.measure(published, asOf, baseline, batch.bars());
        if (result.status() != Impact.Status.PENDING
                && articles.complete(request.articleId(), result)) {
            metrics.counter(
                            "analyzer.articles",
                            "status",
                            result.status().name(),
                            "ticker",
                            request.ticker().name())
                    .increment();
        }
    }
}
