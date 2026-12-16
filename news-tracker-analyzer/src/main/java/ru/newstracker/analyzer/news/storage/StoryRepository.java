package ru.newstracker.analyzer.news.storage;

import java.net.URI;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.news.domain.*;
import tools.jackson.databind.ObjectMapper;

@Repository
public class StoryRepository {
    private final JdbcTemplate db;
    private final ObjectMapper json;

    public StoryRepository(JdbcTemplate db, ObjectMapper json) {
        this.db = db;
        this.json = json;
    }

    public void add(ArticleEvent article, int priority) {
        db.update(
                """
           INSERT INTO stories(url,source,title,published_at,priority) VALUES(?,?,?,?,?)
           ON CONFLICT(url) DO UPDATE SET priority=excluded.priority WHERE stories.priority<excluded.priority
           """,
                article.url().toString(),
                article.source(),
                article.title(),
                Timestamp.from(article.publishedAt()),
                priority);
    }

    public Optional<Story> claim() {
        return db
                .query(
                        """
              WITH due AS (
                SELECT url FROM stories WHERE next_attempt<=now()
                ORDER BY CASE WHEN next_attempt<now()-interval '6 hours' THEN 110
                              WHEN priority>=80 THEN priority
                              WHEN published_at>=now()-interval '12 hours' AND priority>=50 THEN 90
                              ELSE priority END DESC,
                         CASE WHEN next_attempt<now()-interval '6 hours' THEN next_attempt END,
                         published_at DESC LIMIT 1 FOR UPDATE SKIP LOCKED
              )
              UPDATE stories s SET attempts=attempts+1,next_attempt=now()+interval '3 minutes'
              FROM due WHERE s.url=due.url
              RETURNING s.*, ARRAY(SELECT ticker FROM articles WHERE url=s.url AND origin='DIRECT' AND category IS DISTINCT FROM 'UNRELATED') AS mentions
              """,
                        (rs, i) -> {
                            var direct = EnumSet.noneOf(Company.class);
                            for (var ticker : (String[]) rs.getArray("mentions").getArray())
                                direct.add(Company.valueOf(ticker));
                            return new Story(
                                    rs.getString("source"),
                                    rs.getString("title"),
                                    URI.create(rs.getString("url")),
                                    rs.getTimestamp("published_at").toInstant(),
                                    direct,
                                    rs.getInt("attempts"));
                        })
                .stream()
                .findFirst();
    }

    public boolean complete(Story story, Relevance answer, int threshold) {
        return db.update(
                        """
            UPDATE stories SET scores=?::jsonb,tone=?,model=?,threshold=?,next_attempt=NULL
            WHERE url=? AND attempts=? AND model IS NULL
            """,
                        json.writeValueAsString(answer.scores()),
                        answer.tone(),
                        answer.model(),
                        threshold,
                        story.url().toString(),
                        story.attempt())
                == 1;
    }

    public void retry(Story story) {
        db.update(
                """
            UPDATE stories SET next_attempt=now()+interval '30 seconds'*least(120,power(2,least(attempts,7)))
            WHERE url=? AND attempts=? AND model IS NULL
            """,
                story.url().toString(),
                story.attempt());
    }
}
