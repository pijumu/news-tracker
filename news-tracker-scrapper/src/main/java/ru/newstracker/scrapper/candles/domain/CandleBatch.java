package ru.newstracker.scrapper.candles.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record CandleBatch(
        Company ticker, Interval interval, Instant asOf, UUID articleId, List<Candle> bars) {
    public enum Interval {
        DAY,
        INTRADAY,
        MINUTE
    }

    public CandleBatch {
        Objects.requireNonNull(asOf);
        Objects.requireNonNull(ticker);
        Objects.requireNonNull(interval);
        if ((interval == Interval.MINUTE) != (articleId != null))
            throw new IllegalArgumentException("Only a minute batch needs an article id");
        bars = List.copyOf(bars);
        for (int i = 1; i < bars.size(); i++) {
            if (!bars.get(i).start().isAfter(bars.get(i - 1).start()))
                throw new IllegalArgumentException("Unsorted candles");
        }
    }
}
