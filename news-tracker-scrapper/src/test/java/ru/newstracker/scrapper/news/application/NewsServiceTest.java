package ru.newstracker.scrapper.news.application;

import static org.junit.jupiter.api.Assertions.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.net.URI;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.news.domain.*;

class NewsServiceTest {
    private static class DurableQueue implements Outbox {
        final Map<UUID, ArticleEvent> events = new LinkedHashMap<>();
        final Set<UUID> sent = new HashSet<>();
        FeedProgress cursor;

        public Optional<Instant> checkedThrough(String source) {
            return Optional.ofNullable(cursor).map(FeedProgress::through);
        }

        public void enqueue(List<ArticleEvent> incoming) {
            incoming.forEach(e -> events.putIfAbsent(e.id(), e));
        }

        public void stage(FeedProgress progress, List<ArticleEvent> incoming) {
            cursor = progress;
            incoming.forEach(e -> events.putIfAbsent(e.id(), e));
        }

        public List<ArticleEvent> pending() {
            return events.values().stream().filter(e -> !sent.contains(e.id())).toList();
        }

        public void retry(UUID id) {}

        public void acknowledge(UUID id) {
            sent.add(id);
        }
    }

    @Test
    void restartsWithPendingNewsAndAlsoDeliversHeadlinesWithoutAnIssuer() {
        var queue = new DurableQueue();
        var metrics = new SimpleMeterRegistry();
        var first =
                new NewsService(
                        queue,
                        event -> {
                            throw new IllegalStateException("offline");
                        },
                        metrics);
        var page =
                List.of(
                        new Article(
                                "RSS",
                                "Сбер и Яндекс",
                                URI.create("https://example.org/a"),
                                Instant.EPOCH),
                        new Article(
                                "RSS",
                                "Решение ЦБ",
                                URI.create("https://example.org/b"),
                                Instant.EPOCH));
        var cursor = new FeedProgress("RSS", Instant.EPOCH, Instant.EPOCH, null);
        first.stage(cursor, page);
        first.deliver();
        assertEquals(3, queue.pending().size());
        var delivered = new ArrayList<ArticleEvent>();
        var next = new NewsService(queue, delivered::add, metrics);
        assertEquals(Instant.EPOCH, next.lastSuccess("RSS").orElseThrow());
        next.deliver();
        next.stage(cursor, page);
        next.deliver();
        assertEquals(3, delivered.size());
        assertNull(delivered.getLast().ticker());
        assertTrue(queue.pending().isEmpty());
    }

    @Test
    void isolatesOneBadMessageWithoutStoppingOtherPublishers() {
        var queue = new DurableQueue();
        var service =
                new NewsService(
                        queue,
                        event -> {
                            if (event.ticker().equals("SBER"))
                                throw new IllegalStateException("Kafka error");
                        },
                        new SimpleMeterRegistry());
        service.stage(
                new FeedProgress("RSS", Instant.EPOCH, Instant.EPOCH, null),
                List.of(
                        new Article(
                                "RSS",
                                "Сбер и Яндекс",
                                URI.create("https://example.org/a"),
                                Instant.EPOCH)));
        service.deliver();
        assertEquals(1, queue.pending().size());
        assertEquals("SBER", queue.pending().getFirst().ticker());
        assertEquals(1, queue.sent.size());
    }

    @Test
    void recoversFourDayOutageAcrossTwoRestartsEvenIfLiveFeedIsShort() {
        var queue = new DurableQueue();
        var last = Instant.parse("2026-03-01T04:30:00Z");
        var now = last.plusSeconds(4 * 86400);
        queue.cursor = new FeedProgress("RSS", last, null, null);
        var metrics = new SimpleMeterRegistry();
        var feed =
                new Feed() {
                    public String name() {
                        return "RSS";
                    }

                    public List<Article> fetch() {
                        return List.of(
                                new Article(
                                        "RSS",
                                        "Годовой отчёт Сбера",
                                        URI.create("https://example.org/live"),
                                        now));
                    }
                };
        var requested = new ArrayList<Instant>();
        var archive =
                new NewsArchive() {
                    public boolean supports(String source) {
                        return true;
                    }

                    public Page between(String source, Instant from, Instant through) {
                        requested.add(from);
                        return new Page(
                                List.of(
                                        new Article(
                                                source,
                                                "Ставка ЦБ",
                                                URI.create(
                                                        "https://example.org/" + requested.size()),
                                                from.plusSeconds(600))),
                                true);
                    }
                };
        var gaps =
                new GapTracker() {
                    public Optional<MissingRange> due(String source) {
                        return Optional.empty();
                    }

                    public void resolve(MissingRange range) {
                        fail("no gaps");
                    }
                };
        for (int i = 0; i < 2; i++) {
            var news = new NewsService(queue, event -> {}, metrics);
            new FeedPollingService(
                            List.of(feed),
                            news,
                            archive,
                            metrics,
                            java.time.Clock.fixed(now, java.time.ZoneOffset.UTC),
                            gaps)
                    .collect();
        }
        assertEquals(now, queue.cursor.through());
        assertEquals(
                List.of(last.minusSeconds(120), Instant.parse("2026-03-03T20:58:00Z")), requested);
        assertEquals(3, queue.events.size());
    }
}
