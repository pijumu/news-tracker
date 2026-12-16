package ru.newstracker.analyzer.market.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record Quote(
        String ticker,
        String name,
        LocalDate date,
        BigDecimal close,
        BigDecimal previous,
        List<BigDecimal> history) {
    public static Quote of(Company company, List<DailyClose> prices) {
        if (prices.isEmpty())
            return new Quote(company.name(), company.label(), null, null, null, List.of());
        var last = prices.getLast();
        var previous = prices.size() > 1 ? prices.get(prices.size() - 2).close() : null;
        return new Quote(
                company.name(),
                company.label(),
                last.date(),
                last.close(),
                previous,
                prices.stream().map(DailyClose::close).toList());
    }
}
