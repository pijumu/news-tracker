package ru.newstracker.scrapper.reports.domain;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Set;

public record ReportEvent(String ticker, String period, int year, BigDecimal value, URI url) {
    public ReportEvent {
        if (!Set.of("SBER", "YDEX", "T", "RAGR", "GAZP", "MTSS", "PLZL").contains(ticker)
                || !Set.of("FY", "H1").contains(period)
                || year < 2022
                || year > 2100
                || value == null
                || url == null
                || url.getHost() == null
                || !"https".equals(url.getScheme()))
            throw new IllegalArgumentException("Invalid report");
    }

    public String key() {
        return ticker + "-" + period + "-" + year;
    }
}
