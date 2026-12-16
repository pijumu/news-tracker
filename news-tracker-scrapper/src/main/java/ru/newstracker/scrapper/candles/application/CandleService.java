package ru.newstracker.scrapper.candles.application;

import static ru.newstracker.scrapper.candles.domain.CandleBatch.Interval.*;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.newstracker.scrapper.candles.domain.*;

@Service
public class CandleService {
    private static final Logger log = LoggerFactory.getLogger(CandleService.class);
    private final Clock clock;
    private final Exchange exchange;
    private final CandlePublisher publisher;
    private final MeterRegistry metrics;
    private final CandleCursor cursor;

    public CandleService(
            Clock clock,
            Exchange exchange,
            CandlePublisher publisher,
            MeterRegistry metrics,
            CandleCursor cursor) {
        this.cursor = cursor;
        this.clock = clock;
        this.exchange = exchange;
        this.publisher = publisher;
        this.metrics = metrics;
    }

    public void refresh() {
        for (var ticker : Company.values()) {
            try {
                daily(ticker);
                var asOf = clock.instant();
                var today = asOf.atZone(Company.MOSCOW).toLocalDate();
                var bars = exchange.intraday(ticker, today.minusDays(14), today);
                if (!bars.isEmpty()) send(new CandleBatch(ticker, INTRADAY, asOf, null, bars));
            } catch (RuntimeException e) {
                metrics.counter("scrapper.candle.errors", "ticker", ticker.name()).increment();
                log.warn("Failed to refresh {}", ticker, e);
            }
        }
    }

    void daily(Company ticker) {
        var asOf = clock.instant();
        var today = asOf.atZone(Company.MOSCOW).toLocalDate();
        var from = cursor.last(ticker).orElse(Company.START);
        var bars = exchange.daily(ticker, from, today);
        for (int start = 0; start < bars.size(); start += 400) {
            var chunk = bars.subList(start, Math.min(start + 400, bars.size()));
            if (start > 0 && !chunk.getFirst().start().isAfter(bars.get(start - 1).start()))
                throw new IllegalArgumentException("Unsorted history");
            send(new CandleBatch(ticker, DAY, asOf, null, chunk));
            cursor.acknowledge(ticker, chunk.getLast().start().toLocalDate());
        }
    }

    public void window(WindowRequest request) {
        if (request.expiresAt() != null && !clock.instant().isBefore(request.expiresAt())) return;
        var published = LocalDateTime.ofInstant(request.publishedAt(), Company.MOSCOW);
        var asOf = clock.instant();
        var minutes =
                exchange.minutes(request.ticker(), published, published.toLocalDate().plusDays(7));
        send(new CandleBatch(request.ticker(), MINUTE, asOf, request.articleId(), minutes));
    }

    private void send(CandleBatch batch) {
        publisher.publish(batch);
        metrics.counter(
                        "scrapper.candles",
                        "ticker",
                        batch.ticker().name(),
                        "interval",
                        batch.interval().name())
                .increment(batch.bars().size());
    }
}
