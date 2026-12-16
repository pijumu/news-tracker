package ru.newstracker.analyzer.market.storage;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import ru.newstracker.analyzer.market.domain.Company;
import tools.jackson.databind.ObjectMapper;

class ReportsTest {
    @Test
    void everyCompanyHasUniqueComparablePeriodsAndTraceableSources() throws Exception {
        var reports = new Reports(new ObjectMapper());
        for (var ticker : Company.values()) {
            var report = reports.find(ticker);
            var keys = new HashSet<String>();
            assertEquals("млрд ₽", report.get("unit").asString());
            for (var point : report.get("points")) {
                String period = point.get("period").asString();
                assertTrue(Set.of("H1", "FY").contains(period));
                assertTrue(keys.add(period + point.get("year").asInt()));
                assertTrue(point.get("value").isNumber());
                assertEquals("https", URI.create(point.get("url").asString()).getScheme());
            }
            assertTrue(
                    keys.containsAll(
                            Set.of(
                                    "FY2022", "FY2023", "FY2024", "FY2025", "H12024", "H12025",
                                    "H12026")));
        }
    }
}
