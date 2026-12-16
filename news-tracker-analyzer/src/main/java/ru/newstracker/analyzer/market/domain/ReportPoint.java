package ru.newstracker.analyzer.market.domain;

import java.math.BigDecimal;

public record ReportPoint(
        FinancialReport.Period period,
        int year,
        BigDecimal value,
        String url,
        String tone,
        String explanation,
        String model) {}
