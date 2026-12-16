package ru.newstracker.analyzer.news.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import ru.newstracker.analyzer.market.domain.Candle;

public record Impact(Status status, BigDecimal change, LocalDateTime peakAt) {
    static final int WINDOW = 120;
    private static final BigDecimal THRESHOLD = new BigDecimal("5");

    public enum Status {
        PENDING,
        BELOW,
        SIGNAL,
        NO_DATA
    }

    // When the next trade is tomorrow, today's closing price is already known.
    public static LocalDate baselineCutoff(LocalDateTime publication, List<Candle> minutes) {
        var day = publication.toLocalDate();
        return minutes.stream()
                .filter(candle -> candle.volume() > 0)
                .map(Candle::start)
                .filter(time -> !time.isBefore(publication.truncatedTo(ChronoUnit.MINUTES)))
                .findFirst()
                .filter(time -> time.toLocalDate().isAfter(day))
                .map(time -> day.plusDays(1))
                .orElse(day);
    }

    public static Impact measure(
            LocalDateTime publication,
            LocalDateTime now,
            Optional<BigDecimal> previousClose,
            List<Candle> minutes) {
        var boundary = publication.truncatedTo(ChronoUnit.MINUTES);
        var base = previousClose.orElse(null);
        BigDecimal largest = BigDecimal.ZERO;
        LocalDateTime peak = null;
        int bars = 0;

        for (var bar : minutes) {
            if (bar.volume() == 0) continue;
            if (bar.start().isBefore(boundary)) {
                base = bar.close();
                continue;
            }
            // Ignore the partial minute containing the publication, as well as a live candle.
            if (bar.start().isBefore(publication) || bar.start().plusMinutes(1).isAfter(now))
                continue;
            if (base == null || base.signum() <= 0) break;
            for (var extreme : List.of(bar.high(), bar.low())) {
                var delta = extreme.subtract(base);
                if (delta.abs().compareTo(largest.abs()) > 0) {
                    largest = delta;
                    peak = bar.start();
                }
            }
            if (++bars == WINDOW) break;
        }
        if (bars < WINDOW) {
            return new Impact(
                    now.isAfter(publication.plusDays(7)) ? Status.NO_DATA : Status.PENDING,
                    null,
                    null);
        }
        var numerator = largest.movePointRight(2);
        var significant = numerator.abs().compareTo(base.multiply(THRESHOLD)) >= 0;
        return new Impact(
                significant ? Status.SIGNAL : Status.BELOW,
                numerator.divide(base, 6, RoundingMode.HALF_UP),
                peak);
    }
}
