package ru.newstracker.analyzer.news.storage;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.news.domain.*;

@Repository
public class ArticleRepository {
    private final JdbcTemplate db;

    public ArticleRepository(JdbcTemplate db) {
        this.db = db;
    }

    public boolean insert(ArticleEvent event, Category category, String origin) {
        return db.update(
                        """
            INSERT INTO articles(id,ticker,source,title,url,published_at,category,origin)
            VALUES(?,?,?,?,?,?,?,?) ON CONFLICT(ticker,url) DO UPDATE SET origin='DIRECT'
            WHERE articles.origin='MODEL' AND excluded.origin='DIRECT'
            """,
                        event.id(),
                        event.ticker().name(),
                        event.source(),
                        event.title(),
                        event.url().toString(),
                        Timestamp.from(event.publishedAt()),
                        category.name(),
                        origin)
                == 1;
    }

    public record Headline(UUID id, String title) {}

    public List<Headline> unclassified() {
        return db.query(
                "SELECT id,title FROM articles WHERE category IS NULL LIMIT 100",
                (rs, i) -> new Headline(rs.getObject(1, UUID.class), rs.getString(2)));
    }

    public void classify(UUID id, Category category) {
        db.update(
                "UPDATE articles SET category=? WHERE id=? AND category IS NULL",
                category.name(),
                id);
    }

    // One atomic lease. A lost request or a crashed worker becomes eligible again.
    public List<WindowRequest> claim() {
        return db.query(
                """
            WITH due AS (
                SELECT id FROM articles a
                WHERE status='PENDING' AND next_attempt<=now()
                  AND published_at<=now()-interval '120 minutes'
                  AND EXISTS (SELECT FROM candles c WHERE c.ticker=a.ticker)
                ORDER BY next_attempt, published_at LIMIT 24 FOR UPDATE SKIP LOCKED
            )
            UPDATE articles a SET next_attempt=now()+interval '5 minutes'
            FROM due WHERE a.id=due.id RETURNING a.id,a.ticker,a.published_at,a.next_attempt
            """,
                (rs, i) ->
                        new WindowRequest(
                                rs.getObject(1, UUID.class),
                                Company.valueOf(rs.getString(2)),
                                rs.getTimestamp(3).toInstant(),
                                rs.getTimestamp(4).toInstant()));
    }

    public Optional<WindowRequest> pending(UUID id, Company ticker) {
        return db
                .query(
                        "SELECT published_at,next_attempt FROM articles WHERE id=? AND ticker=? AND status='PENDING'",
                        (rs, i) ->
                                new WindowRequest(
                                        id,
                                        ticker,
                                        rs.getTimestamp(1).toInstant(),
                                        rs.getTimestamp(2).toInstant()),
                        id,
                        ticker.name())
                .stream()
                .findFirst();
    }

    public boolean complete(UUID id, Impact result) {
        var peak =
                result.peakAt() == null
                        ? null
                        : Timestamp.from(result.peakAt().atZone(Company.MOSCOW).toInstant());
        return db.update(
                        """
            UPDATE articles SET status=?,change_pct=?,peak_at=?,next_attempt=NULL
            WHERE id=? AND status='PENDING'
            """,
                        result.status().name(),
                        result.change(),
                        peak,
                        id)
                == 1;
    }
}
