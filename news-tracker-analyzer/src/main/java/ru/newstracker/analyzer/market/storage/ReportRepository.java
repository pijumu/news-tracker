package ru.newstracker.analyzer.market.storage;

import java.net.URI;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.newstracker.analyzer.market.domain.*;

@Repository
public class ReportRepository {
    public record Work(FinancialReport report, int revision, int attempt) {}

    private final JdbcTemplate db;

    public ReportRepository(JdbcTemplate db) {
        this.db = db;
    }

    @Transactional
    public void seed(List<FinancialReport> reports) {
        for (var report : reports) save(report, false);
    }

    @Transactional
    public void save(FinancialReport report) {
        save(report, true);
    }

    private void save(FinancialReport r, boolean external) {
        int changed =
                db.update(
                        """
           INSERT INTO financial_reports AS old(ticker,period,year,value,url,external_source) VALUES(?,?,?,?,?,?)
           ON CONFLICT(ticker,period,year) DO UPDATE SET value=excluded.value,url=excluded.url,external_source=excluded.external_source
           WHERE (excluded.external_source OR NOT old.external_source)
            AND (old.value,old.url) IS DISTINCT FROM (excluded.value,excluded.url)
           """,
                        r.ticker().name(),
                        r.period().name(),
                        r.year(),
                        r.value(),
                        r.url().toString(),
                        external);
        if (changed > 0)
            db.update(
                    """
            UPDATE financial_reports SET revision=revision+1, attempts=0, next_attempt=now(),model=NULL,tone=NULL,explanation=NULL
            WHERE ticker=? AND period=? AND year>=?
            """,
                    r.ticker().name(),
                    r.period().name(),
                    r.year());
        else if (external)
            db.update(
                    """
            UPDATE financial_reports SET external_source=true WHERE ticker=? AND period=? AND year=? AND NOT external_source
            """,
                    r.ticker().name(),
                    r.period().name(),
                    r.year());
    }

    public List<ReportPoint> points(Company ticker) {
        return db.query(
                """
            SELECT period, year, value, url, tone, explanation, model FROM financial_reports WHERE ticker=? ORDER BY period,year
            """,
                (rs, i) ->
                        new ReportPoint(
                                FinancialReport.Period.valueOf(rs.getString(1)),
                                rs.getInt(2),
                                rs.getBigDecimal(3),
                                rs.getString(4),
                                rs.getString(5),
                                rs.getString(6),
                                rs.getString(7)),
                ticker.name());
    }

    public Optional<Work> claim() {
        return db
                .query(
                        """
            WITH due AS (
                SELECT ticker,period,year FROM financial_reports r
                WHERE next_attempt<=now() AND EXISTS(
                    SELECT 1 FROM financial_reports p WHERE p.ticker=r.ticker AND p.period=r.period AND p.year<r.year)
                ORDER BY external_source DESC,year + CASE WHEN period='FY' THEN 1 ELSE 0 END DESC,period DESC,ticker LIMIT 1 FOR UPDATE SKIP LOCKED
            )
            UPDATE financial_reports f SET attempts=f.attempts+1,next_attempt=now()+interval '3 minutes'
            FROM due WHERE (f.ticker,f.period,f.year)=(due.ticker,due.period,due.year)
            RETURNING f.*
            """,
                        (rs, i) ->
                                new Work(
                                        new FinancialReport(
                                                Company.valueOf(rs.getString("ticker")),
                                                FinancialReport.Period.valueOf(
                                                        rs.getString("period")),
                                                rs.getInt("year"),
                                                rs.getBigDecimal("value"),
                                                URI.create(rs.getString("url"))),
                                        rs.getInt("revision"),
                                        rs.getInt("attempts")))
                .stream()
                .findFirst();
    }

    public void complete(Work work, String tone, String explanation, String model) {
        var r = work.report();
        db.update(
                """
           UPDATE financial_reports SET tone=?,explanation=?,model=?,next_attempt=NULL
           WHERE ticker=? AND period=? AND year=? AND revision=? AND attempts=?
           """,
                tone,
                explanation,
                model,
                r.ticker().name(),
                r.period().name(),
                r.year(),
                work.revision(),
                work.attempt());
    }

    public void retry(Work work) {
        var r = work.report();
        db.update(
                """
           UPDATE financial_reports SET next_attempt=now()+interval '30 seconds'*least(120,power(2,least(attempts,7)))
           WHERE ticker=? AND period=? AND year=? AND revision=? AND attempts=?
           """,
                r.ticker().name(),
                r.period().name(),
                r.year(),
                work.revision(),
                work.attempt());
    }
}
