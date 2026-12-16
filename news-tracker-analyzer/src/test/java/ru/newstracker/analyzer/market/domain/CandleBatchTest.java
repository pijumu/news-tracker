package ru.newstracker.analyzer.market.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class CandleBatchTest {
    @Test
    void rejectsInvalidPriceDataBeforeStorage() {
        var now = LocalDateTime.of(2026, 1, 1, 10, 0);
        var p = BigDecimal.TEN;
        assertThrows(
                IllegalArgumentException.class, () -> new Candle(now, p, p, BigDecimal.ZERO, p, 0));
        assertThrows(
                IllegalArgumentException.class,
                () -> new Candle(now, p, p, BigDecimal.ONE, p.add(p), 1));
        var candle = new Candle(now, p, p, p, p, 10);
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new CandleBatch(
                                Company.T,
                                CandleBatch.Interval.DAY,
                                Instant.EPOCH,
                                null,
                                List.of(candle, candle)));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new CandleBatch(
                                Company.T,
                                CandleBatch.Interval.MINUTE,
                                Instant.EPOCH,
                                null,
                                List.of(candle)));
    }
}
