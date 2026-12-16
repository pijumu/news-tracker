package ru.newstracker.analyzer.review.storage;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReviewCounts {
    private final JdbcTemplate db;

    public ReviewCounts(JdbcTemplate db) {
        this.db = db;
    }

    public record Counts(
            long reviewed, long waiting, long reports, long pendingReports, long indirect) {}

    public Counts load() {
        return db.queryForObject(
                """
            SELECT count(scores),count(*)-count(scores),
               (SELECT count(model) FROM financial_reports),
               (SELECT count(*) FROM financial_reports r WHERE r.model IS NULL AND EXISTS(
                  SELECT FROM financial_reports p WHERE p.ticker=r.ticker AND p.period=r.period AND p.year<r.year)),
               (SELECT count(*) FROM articles WHERE origin='MODEL')
            FROM stories
            """,
                (rs, i) ->
                        new Counts(
                                rs.getLong(1),
                                rs.getLong(2),
                                rs.getLong(3),
                                rs.getLong(4),
                                rs.getLong(5)));
    }
}
