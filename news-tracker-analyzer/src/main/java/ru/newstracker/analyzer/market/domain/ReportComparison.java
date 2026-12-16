package ru.newstracker.analyzer.market.domain;

import java.math.*;
import java.util.*;
import java.util.stream.Collectors;

public record ReportComparison(
        FinancialReport current, String metric, String unit, List<ReportPoint> points) {
    public String context() {
        var period = current.period() == FinancialReport.Period.FY ? "год" : "I полугодие";
        var history =
                points.stream()
                        .filter(p -> p.period() == current.period() && p.year() < current.year())
                        .sorted(Comparator.comparingInt(ReportPoint::year))
                        .toList();
        var values =
                history.stream()
                        .map(p -> p.year() + " = " + p.value().toPlainString())
                        .collect(Collectors.joining(", "));
        return "%s. %s, %s. Период: %s. История: %s. Новый отчёт %d = %s. Год к году: %s."
                .formatted(
                        current.ticker().label(),
                        metric,
                        unit,
                        period,
                        values.isEmpty() ? "нет" : values,
                        current.year(),
                        current.value().toPlainString(),
                        history.stream()
                                .filter(p -> p.year() == current.year() - 1)
                                .findFirst()
                                .map(p -> change(p.value()))
                                .orElse("нет базы"));
    }

    private String change(BigDecimal past) {
        if (past.signum() <= 0) return "база неположительна, процент не определён";
        var pct =
                current.value()
                        .subtract(past)
                        .movePointRight(2)
                        .divide(past, 2, RoundingMode.HALF_UP);
        return (pct.signum() > 0 ? "+" : "") + pct.toPlainString() + "%";
    }
}
