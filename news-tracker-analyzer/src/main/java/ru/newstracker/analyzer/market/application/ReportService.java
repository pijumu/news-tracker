package ru.newstracker.analyzer.market.application;

import java.net.URI;
import java.util.*;
import org.springframework.stereotype.Service;
import ru.newstracker.analyzer.intelligence.application.*;
import ru.newstracker.analyzer.market.domain.*;
import ru.newstracker.analyzer.market.storage.*;
import ru.newstracker.analyzer.support.DatabaseRetry;

@Service
public class ReportService {
    public record Series(String metric, String unit, List<ReportPoint> points) {}

    private final Reports catalog;
    private final ReportRepository data;
    private final ReportAnalyst analyst;
    private final DatabaseRetry retry;

    public ReportService(
            Reports catalog, ReportRepository data, ReportAnalyst analyst, DatabaseRetry retry) {
        this.catalog = catalog;
        this.data = data;
        this.analyst = analyst;
        this.retry = retry;
    }

    public void initialize() {
        var reports = new ArrayList<FinancialReport>();
        for (var ticker : Company.values())
            for (var p : catalog.find(ticker).path("points")) {
                reports.add(
                        new FinancialReport(
                                ticker,
                                FinancialReport.Period.valueOf(p.path("period").asString()),
                                p.path("year").asInt(),
                                p.path("value").decimalValue(),
                                URI.create(p.path("url").asString())));
            }
        retry.run(() -> data.seed(reports));
    }

    public void receive(FinancialReport report) {
        data.save(report);
    }

    public Series series(Company ticker) {
        var definition = catalog.find(ticker);
        return new Series(
                definition.path("metric").asString(),
                definition.path("unit").asString(),
                retry.call(() -> data.points(ticker)));
    }

    public boolean review() {
        var pending = data.claim();
        if (pending.isEmpty()) return false;
        var work = pending.get();
        try {
            var series = series(work.report().ticker());
            var comparison =
                    new ReportComparison(
                            work.report(), series.metric(), series.unit(), series.points());
            var opinion = analyst.analyze(comparison);
            data.complete(work, opinion.tone(), opinion.explanation(), opinion.model());
            return true;
        } catch (RuntimeException e) {
            data.retry(work);
            throw e;
        }
    }
}
