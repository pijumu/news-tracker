package ru.newstracker.scrapper.news.storage;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CollectionCounts {
    private final JdbcTemplate db;

    public CollectionCounts(JdbcTemplate db) {
        this.db = db;
    }

    public record Counts(long pending, long quarantine, long gaps) {}

    public Counts load() {
        return db.queryForObject(
                """
            SELECT count(*) FILTER(WHERE NOT quarantined),count(*) FILTER(WHERE quarantined),
                 (SELECT count(*) FROM scrapper.feed_gaps)
            FROM scrapper.news_outbox WHERE published_at IS NULL
            """,
                (rs, i) -> new Counts(rs.getLong(1), rs.getLong(2), rs.getLong(3)));
    }
}
