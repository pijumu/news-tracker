package ru.newstracker.analyzer.market.domain;

import java.time.ZoneId;

public enum Company {
    SBER("Сбербанк"),
    YDEX("Яндекс"),
    T("Т-Технологии"),
    RAGR("Русагро"),
    GAZP("Газпром"),
    MTSS("МТС"),
    PLZL("Полюс");
    public static final ZoneId MOSCOW = ZoneId.of("Europe/Moscow");
    private final String label;

    Company(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
