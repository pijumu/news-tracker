package ru.newstracker.analyzer.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.newstracker.analyzer.market.domain.Candle;

class ImpactTest {
    private static final LocalDateTime POST = LocalDateTime.of(2025, 2, 18, 11, 0);
    private static final BigDecimal BASE = new BigDecimal("100");

    @ParameterizedTest
    @CsvSource({
        "105,100,SIGNAL,5",
        "100,95,SIGNAL,-5",
        "104.9999999,100,BELOW,5",
        "106,91,SIGNAL,-9",
        "100,100,BELOW,0"
    })
    void comparesAbsoluteMoveBeforeRounding(
            String high, String low, Impact.Status status, String pct) {
        var series = minutes(POST, 120);
        series.set(119, bar(POST.plusMinutes(119), high, low));
        var result = measure(series);
        assertEquals(status, result.status());
        assertEquals(0, new BigDecimal(pct).compareTo(result.change()));
        if (status == Impact.Status.SIGNAL) assertEquals(POST.plusMinutes(119), result.peakAt());
    }

    @Test
    void ignoresPrePublicationAndPartialMinuteAndStopsAfter120Bars() {
        var series = minutes(POST.plusMinutes(1), 120);
        series.addFirst(bar(POST, "175", "50"));
        series.addFirst(bar(POST.minusMinutes(1), "201", "50"));
        series.add(bar(POST.plusMinutes(121), "150", "77"));
        var result =
                Impact.measure(
                        POST.plusSeconds(5),
                        POST.plusHours(4),
                        Optional.of(BigDecimal.ONE),
                        series);
        assertEquals(Impact.Status.BELOW, result.status());
        assertEquals(0, result.change().signum());
    }

    @Test
    void skipsEmptyMinutesInBaselineAndWindow() {
        var series = minutes(POST.plusDays(1), 119);
        series.addFirst(new Candle(POST, BASE, BASE.multiply(BigDecimal.TWO), BASE, BASE, 0));
        series.addFirst(
                new Candle(POST.minusMinutes(1), BASE, BASE, BigDecimal.ONE, BigDecimal.ONE, 0));
        assertEquals(POST.toLocalDate().plusDays(1), Impact.baselineCutoff(POST, series));
        assertEquals(Impact.Status.NO_DATA, measure(series).status());
        series.add(bar(POST.plusDays(1).plusMinutes(119), "100", "100"));
        assertEquals(Impact.Status.BELOW, measure(series).status());
    }

    @Test
    void waitsForCompletedCandles() {
        var result =
                Impact.measure(
                        POST,
                        POST.plusMinutes(119).plusSeconds(59),
                        Optional.of(BASE),
                        minutes(POST, 120));
        assertEquals(Impact.Status.PENDING, result.status());
        assertNull(result.change());
    }

    @Test
    void selectsLastCompletedDailyCloseWithoutLookingAhead() {
        var day = POST.toLocalDate();
        assertEquals(day, Impact.baselineCutoff(POST, minutes(POST.plusHours(1), 120)));
        assertEquals(day.plusDays(1), Impact.baselineCutoff(POST, minutes(POST.plusDays(3), 120)));
        assertEquals(day, Impact.baselineCutoff(POST, List.of()));
    }

    @Test
    void carriesAcrossNonTradingHours() {
        var series = minutes(POST.plusDays(2), 120);
        series.set(0, bar(POST.plusDays(2), "115", "100"));
        assertEquals(Impact.Status.SIGNAL, measure(series).status());
    }

    @Test
    void neverInventsPricesWhenBaselineIsMissing() {
        assertEquals(
                Impact.Status.NO_DATA,
                Impact.measure(POST, POST.plusDays(8), Optional.empty(), minutes(POST, 120))
                        .status());
    }

    @Test
    void expiresAnIncompleteWindow() {
        assertEquals(Impact.Status.NO_DATA, measure(minutes(POST, 119)).status());
    }

    private static Impact measure(List<Candle> bars) {
        return Impact.measure(POST, POST.plusDays(8), Optional.of(BASE), bars);
    }

    private static List<Candle> minutes(LocalDateTime start, int count) {
        var bars = new ArrayList<Candle>();
        for (int i = 0; i < count; i++) bars.add(bar(start.plusMinutes(i), "100", "100"));
        return bars;
    }

    private static Candle bar(LocalDateTime time, String high, String low) {
        return new Candle(time, BASE, new BigDecimal(high), new BigDecimal(low), BASE, 1);
    }
}
