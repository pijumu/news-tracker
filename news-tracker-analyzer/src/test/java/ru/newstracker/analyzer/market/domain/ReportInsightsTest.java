package ru.newstracker.analyzer.market.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.net.URI;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.analyzer.market.domain.FinancialReport.Period;

class ReportInsightsTest {
    ReportPoint point(int year, String value, Period period) {
        return new ReportPoint(
                period, year, new BigDecimal(value), "https://example.org", null, null, null);
    }

    ReportComparison comparison(String value) {
        return new ReportComparison(
                new FinancialReport(
                        Company.SBER,
                        Period.H1,
                        2026,
                        new BigDecimal(value),
                        URI.create("https://example.org")),
                "Чистая прибыль",
                "млрд ₽",
                List.of(
                        point(2024, "816.1", Period.H1),
                        point(2025, "859", Period.H1),
                        point(2025, "1705.9", Period.FY),
                        point(2027, "2000", Period.H1)));
    }

    @Test
    void comparisonExcludesLaterReportsAndAnnualData() {
        var values = comparison("1019.1");
        assertFalse(values.context().contains("1705.9"));
        assertFalse(values.context().contains("2027"));
        assertTrue(values.context().contains("+18.64%"));
        assertTrue(ReportInsights.derive(values).explain("pace").contains("увеличился"));
    }

    @Test
    void modelCannotDescribeAFallAsContinuedGrowth() {
        var facts = ReportInsights.derive(comparison("800"));
        assertTrue(facts.explain("reversal").contains("снизилась"));
        assertThrows(IllegalArgumentException.class, () -> facts.explain("pace"));
        assertFalse(facts.interpretations().containsKey("high"));
    }
}
