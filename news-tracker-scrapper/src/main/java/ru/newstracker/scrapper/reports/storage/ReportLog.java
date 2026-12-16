package ru.newstracker.scrapper.reports.storage;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import ru.newstracker.scrapper.reports.application.ReportCursor;

@Repository
class ReportLog implements ReportCursor {
    private final JdbcClient db;

    ReportLog(JdbcClient db) {
        this.db = db;
    }

    public boolean seen(String file, String hash) {
        return db.sql(
                        "SELECT EXISTS(SELECT 1 FROM scrapper.report_cursor WHERE filename=? AND fingerprint=?)")
                .param(file)
                .param(hash)
                .query(Boolean.class)
                .single();
    }

    public void acknowledge(String file, String hash) {
        db.sql(
                        """
           INSERT INTO scrapper.report_cursor(filename,fingerprint) VALUES(?,?)
           ON CONFLICT(filename) DO UPDATE SET fingerprint=excluded.fingerprint,acknowledged_at=now()
           """)
                .param(file)
                .param(hash)
                .update();
    }
}
