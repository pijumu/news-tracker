package ru.newstracker.scrapper.news.application;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.*;
import java.util.*;
import java.util.concurrent.Executors;
import org.slf4j.*;
import org.springframework.stereotype.Service;
import ru.newstracker.scrapper.news.domain.*;

@Service
public class FeedPollingService {
    private static final Logger log = LoggerFactory.getLogger(FeedPollingService.class);
    private final List<Feed> feeds;
    private final NewsService news;
    private final NewsArchive archive;
    private final MeterRegistry metrics;
    private final Clock clock;
    private final GapTracker gaps;

    public FeedPollingService(
            List<Feed> feeds,
            NewsService news,
            NewsArchive archive,
            MeterRegistry metrics,
            Clock clock,
            GapTracker gaps) {
        this.gaps = gaps;
        this.feeds = feeds;
        this.news = news;
        this.archive = archive;
        this.metrics = metrics;
        this.clock = clock;
    }

    public void collect() {
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            feeds.forEach(feed -> workers.execute(() -> poll(feed)));
        }
    }

    private void poll(Feed feed) {
        String source = feed.name();
        try {
            metrics.timer("scrapper.cycle", "source", source)
                    .record(() -> collect(feed, clock.instant()));
            metrics.counter("scrapper.polls", "source", source, "status", "SUCCESS").increment();
        } catch (RuntimeException e) {
            metrics.counter("scrapper.polls", "source", source, "status", "ERROR").increment();
            log.warn("Failed to collect {}", source, e);
        }
    }

    private void collect(Feed feed, Instant now) {
        var source = feed.name();
        var last = news.lastSuccess(source).orElse(null);
        var items =
                new ArrayList<>(
                        metrics.timer("scrapper.fetch", "source", source).record(feed::fetch));
        if (items.isEmpty()) return;
        var oldest = items.stream().map(Article::publishedAt).min(Instant::compareTo).orElseThrow();
        var plan = RecoveryPlan.plan(last, oldest, now, archive.supports(source));
        boolean gap = plan.gap();
        if (plan.from() != null) {
            NewsArchive.Page page;
            try {
                page = archive.between(source, plan.from(), plan.through());
            } catch (RuntimeException failure) {
                news.stage(new FeedProgress(source, last, oldest, null), items);
                throw failure;
            }
            items.addAll(page.articles());
            gap = !page.complete();
            metrics.counter("scrapper.backfill", "source", source)
                    .increment(page.articles().size());
        }
        if (gap) metrics.counter("scrapper.gaps", "source", source).increment();
        news.stage(new FeedProgress(source, plan.through(), oldest, gap ? last : null), items);
        metrics.counter("scrapper.fetched", "source", source).increment(items.size());
        if (archive.supports(source)) gaps.due(source).ifPresent(this::retryRange);
    }

    private void retryRange(MissingRange range) {
        var page =
                archive.between(range.source(), range.since().minusSeconds(120), range.through());
        // Retrying a range must never move the main feed position.
        news.enqueue(page.articles());
        if (page.complete()) gaps.resolve(range);
    }
}
