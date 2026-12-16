package ru.newstracker.scrapper.news.storage;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.newstracker.scrapper.news.application.Outbox;
import ru.newstracker.scrapper.news.domain.*;
import tools.jackson.databind.ObjectMapper;

@Repository
public class NewsOutbox implements Outbox {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public NewsOutbox(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    public Optional<Instant> checkedThrough(String source) {
        return db
                .query(
                        "SELECT checked_through FROM scrapper.feed_cursor WHERE source=?",
                        (rs, i) -> rs.getTimestamp(1).toInstant(),
                        source)
                .stream()
                .findFirst();
    }

    @Transactional
    public void enqueue(List<ArticleEvent> events) {
        if (!events.isEmpty())
            db.batchUpdate(
                    """
            INSERT INTO scrapper.news_outbox(id,source,payload)
            VALUES (?,?,?) ON CONFLICT DO NOTHING
            """,
                    events,
                    200,
                    (ps, event) -> {
                        ps.setObject(1, event.id());
                        ps.setString(2, event.source());
                        ps.setString(3, json.writeValueAsString(event));
                    });
    }

    @Transactional
    public void stage(FeedProgress progress, List<ArticleEvent> events) {
        enqueue(events);
        if (progress.gapSince() != null)
            db.update(
                    """
            INSERT INTO scrapper.feed_gaps(source,since,through) VALUES(?,?,?) ON CONFLICT DO NOTHING
            """,
                    progress.source(),
                    timestamp(progress.gapSince()),
                    timestamp(progress.through()));
        db.update(
                """
            INSERT INTO scrapper.feed_cursor AS c (source,checked_through,oldest_available,gap_since)
            VALUES (?,?,?,?)
            ON CONFLICT (source) DO UPDATE SET checked_through=excluded.checked_through,
                oldest_available=excluded.oldest_available,
                gap_since=coalesce(c.gap_since,excluded.gap_since),updated_at=now()
            WHERE excluded.checked_through>=c.checked_through
            """,
                progress.source(),
                timestamp(progress.through()),
                timestamp(progress.oldest()),
                timestamp(progress.gapSince()));
    }

    private static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }

    public List<ArticleEvent> pending() {
        record Row(UUID id, String payload) {}
        var rows =
                db.query(
                        """
            SELECT id,payload FROM scrapper.news_outbox
            WHERE published_at IS NULL AND NOT quarantined AND next_attempt<=now()
            ORDER BY queued_at,id LIMIT 500
            """,
                        (rs, i) -> new Row(rs.getObject(1, UUID.class), rs.getString(2)));
        var events = new ArrayList<ArticleEvent>();
        for (var row : rows)
            try {
                if (row.payload().length() > 200000)
                    throw new IllegalArgumentException("Oversized news payload");
                events.add(json.readValue(row.payload(), ArticleEvent.class));
            } catch (RuntimeException invalid) {
                db.update("UPDATE scrapper.news_outbox SET quarantined=true WHERE id=?", row.id());
            }
        return events;
    }

    public void retry(UUID id) {
        db.update(
                """
            UPDATE scrapper.news_outbox SET attempts=attempts+1,
            next_attempt=now()+interval '5 seconds'*least(120,power(2,least(attempts,7))) WHERE id=?
            """,
                id);
    }

    public void acknowledge(UUID id) {
        db.update("UPDATE scrapper.news_outbox SET published_at=now() WHERE id=?", id);
    }
}
