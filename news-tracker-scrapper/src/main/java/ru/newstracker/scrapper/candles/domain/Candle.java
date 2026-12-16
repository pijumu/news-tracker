package ru.newstracker.scrapper.candles.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Candle(
        LocalDateTime start,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        long volume) {
    public Candle {
        if (start == null
                || open == null
                || high == null
                || low == null
                || close == null
                || volume < 0
                || low.signum() <= 0
                || low.compareTo(open.min(close)) > 0
                || high.compareTo(open.max(close)) < 0)
            throw new IllegalArgumentException("Invalid OHLCV");
    }
}
