package ru.newstracker.scrapper.candles.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public enum Company {
    SBER("Сбербанк"),
    YDEX("Яндекс", "YNDX", LocalDate.of(2024, 7, 24)),
    T("Т-Технологии"),
    RAGR("Русагро", "AGRO", LocalDate.of(2025, 2, 17)),
    GAZP("Газпром"),
    MTSS("МТС"),
    PLZL("Полюс");

    public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
    public static final LocalDate START = LocalDate.of(2022, 1, 1);
    private final String label;
    private final String predecessor;
    private final LocalDate transition;

    Company(String label) {
        this(label, null, LocalDate.MIN);
    }

    Company(String label, String predecessor, LocalDate transition) {
        this.label = label;
        this.predecessor = predecessor;
        this.transition = transition;
    }

    public String label() {
        return label;
    }

    public String symbolAt(LocalDate day) {
        return predecessor != null && day.isBefore(transition) ? predecessor : name();
    }

    public List<Period> periods(LocalDate from, LocalDate until) {
        if (predecessor == null || !from.isBefore(transition))
            return List.of(new Period(name(), from, until));
        if (until.isBefore(transition)) return List.of(new Period(predecessor, from, until));
        return List.of(
                new Period(predecessor, from, transition.minusDays(1)),
                new Period(name(), transition, until));
    }

    public record Period(String symbol, LocalDate from, LocalDate until) {}

    public static BigDecimal adjusted(String symbol, BigDecimal price) {
        // ISS already adjusts T and PLZL for splits. AGRO is a separate GDR series.
        return symbol.equals("AGRO")
                ? price.divide(new BigDecimal("7.0135"), 6, RoundingMode.HALF_UP)
                : price.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros();
    }
}
