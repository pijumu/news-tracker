package ru.newstracker.analyzer.news.storage;

import java.util.EnumMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.newstracker.analyzer.news.domain.Category;
import ru.newstracker.analyzer.news.domain.Impact.Status;

@Repository
public class QueueRepository {
    private final JdbcTemplate db;

    public QueueRepository(JdbcTemplate db) {
        this.db = db;
    }

    public Map<Status, Long> totals() {
        var values = new EnumMap<Status, Long>(Status.class);
        db.query(
                "SELECT status,count(*) FROM articles WHERE category IS DISTINCT FROM 'UNRELATED' GROUP BY status",
                rs -> {
                    values.put(Status.valueOf(rs.getString(1)), rs.getLong(2));
                });
        return values;
    }

    public Map<Category, Long> categories() {
        var values = new EnumMap<Category, Long>(Category.class);
        db.query(
                "SELECT category,count(*) FROM articles WHERE category IS NOT NULL GROUP BY category",
                rs -> {
                    values.put(Category.valueOf(rs.getString(1)), rs.getLong(2));
                });
        return values;
    }

    public long oldest() {
        return db.queryForObject(
                """
            SELECT coalesce(extract(epoch from now()-min(received_at)),0)::bigint
            FROM articles WHERE status='PENDING'
            """,
                Long.class);
    }
}
