package ru.newstracker.analyzer.news.storage;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.news.domain.Filter;
import ru.newstracker.analyzer.news.domain.Item;

@Repository
public class NewsFeed {
    private final JdbcClient db;
    private final tools.jackson.databind.ObjectMapper json;

    public NewsFeed(JdbcClient db, tools.jackson.databind.ObjectMapper json) {
        this.json = json;
        this.db = db;
    }

    public List<Item> list(Company company, Filter filter, UUID before) {
        return db.sql(
                        """
              SELECT a.*,s.scores,s.tone,s.model, b.article_id IS NOT NULL AS saved
              FROM articles a LEFT JOIN stories s ON s.url=a.url LEFT JOIN bookmarks b ON a.id=b.article_id
              WHERE a.ticker=:ticker
                AND (:filter='SAVED' OR a.category IS DISTINCT FROM 'UNRELATED')
                AND CASE :filter
                    WHEN 'ALL' THEN true
                    WHEN 'IMPORTANT' THEN a.category <> 'OTHER'
                    WHEN 'DEALS' THEN a.category IN ('CAPITAL','DEAL','EXPANSION')
                    WHEN 'SIGNAL' THEN a.status='SIGNAL'
                    WHEN 'UP' THEN a.status='SIGNAL' AND a.change_pct>0
                    WHEN 'DOWN' THEN a.status='SIGNAL' AND a.change_pct<0
                    WHEN 'SAVED' THEN b.article_id IS NOT NULL
                    END
                AND (CAST(:before AS uuid) IS NULL OR (a.published_at,a.id) <
                    (SELECT published_at,id FROM articles WHERE id=:before AND ticker=:ticker))
              ORDER BY a.published_at DESC,a.id DESC LIMIT 250
              """)
                .param("ticker", company.name())
                .param("filter", filter.name())
                .param("before", before)
                .query(this::item)
                .list();
    }

    private Item item(ResultSet rs, int row) throws SQLException {
        var peak = rs.getTimestamp("peak_at");
        return new Item(
                rs.getObject("id", UUID.class),
                rs.getString("title"),
                rs.getString("source"),
                rs.getString("url"),
                rs.getTimestamp("published_at").toInstant(),
                rs.getString("status"),
                rs.getString("category"),
                rs.getBigDecimal("change_pct"),
                peak == null ? null : peak.toInstant(),
                rs.getBoolean("saved"),
                rs.getString("scores") == null
                        ? null
                        : json.readValue(
                                rs.getString("scores"),
                                new tools.jackson.core.type.TypeReference<
                                        java.util.Map<String, Integer>>() {}),
                rs.getString("tone"),
                rs.getString("model"),
                rs.getString("origin"));
    }

    public void save(UUID id) {
        db.sql(
                        "INSERT INTO bookmarks(article_id) SELECT id FROM articles WHERE id=:id ON CONFLICT DO NOTHING")
                .param("id", id)
                .update();
    }

    public void remove(UUID id) {
        db.sql("DELETE FROM bookmarks WHERE article_id=:id").param("id", id).update();
    }
}
