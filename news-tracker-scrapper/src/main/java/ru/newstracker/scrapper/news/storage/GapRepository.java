package ru.newstracker.scrapper.news.storage;

import java.sql.Timestamp;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.newstracker.scrapper.news.application.GapTracker;
import ru.newstracker.scrapper.news.domain.MissingRange;

@Repository
class GapRepository implements GapTracker {
    private final JdbcTemplate db;

    GapRepository(JdbcTemplate db) {
        this.db = db;
    }

    public Optional<MissingRange> due(String source) {
        return db
                .query(
                        """
            UPDATE scrapper.feed_gaps SET attempts=attempts+1,next_attempt=now()+ interval '30 minutes'*least(48,power(2,least(attempts,6)))
            WHERE source=? AND since=(SELECT since FROM scrapper.feed_gaps WHERE source=? AND next_attempt<=now()
                ORDER BY next_attempt LIMIT 1 FOR UPDATE SKIP LOCKED)
            RETURNING since,through
            """,
                        (rs, i) ->
                                new MissingRange(
                                        source,
                                        rs.getTimestamp(1).toInstant(),
                                        rs.getTimestamp(2).toInstant()),
                        source,
                        source)
                .stream()
                .findFirst();
    }

    @Transactional
    public void resolve(MissingRange range) {
        db.update(
                "DELETE FROM scrapper.feed_gaps WHERE source=? AND since=? AND through=?",
                range.source(),
                Timestamp.from(range.since()),
                Timestamp.from(range.through()));
        db.update(
                """
           UPDATE scrapper.feed_cursor c SET gap_since=(SELECT min(since) FROM scrapper.feed_gaps g WHERE g.source=c.source)
           WHERE c.source=?
           """,
                range.source());
    }
}
