package ru.newstracker.analyzer.market.domain;

import java.math.BigDecimal;
import java.net.URI;
import java.util.Objects;

public record FinancialReport(Company ticker, Period period, int year, BigDecimal value, URI url) {
    public enum Period {
        FY,
        H1
    }

    public FinancialReport {
        Objects.requireNonNull(ticker);
        Objects.requireNonNull(period);
        Objects.requireNonNull(value);
        if (year < 2022
                || year > 2100
                || url == null
                || url.getHost() == null
                || !"https".equals(url.getScheme()))
            throw new IllegalArgumentException("Invalid report");
    }
}
