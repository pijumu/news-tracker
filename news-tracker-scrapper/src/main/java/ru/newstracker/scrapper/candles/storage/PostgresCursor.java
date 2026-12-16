package ru.newstracker.scrapper.candles.storage;

import java.time.LocalDate;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import ru.newstracker.scrapper.candles.application.CandleCursor;
import ru.newstracker.scrapper.candles.domain.Company;

@Repository
class PostgresCursor implements CandleCursor {
    private final JdbcClient db;

    PostgresCursor(JdbcClient db) {
        this.db = db;
    }

    public Optional<LocalDate> last(Company ticker) {
        return db.sql("SELECT last_day FROM scrapper.candle_cursor WHERE ticker=?")
                .param(ticker.name())
                .query(LocalDate.class)
                .optional();
    }

    public void acknowledge(Company ticker, LocalDate day) {
        db.sql(
                        """
            INSERT INTO scrapper.candle_cursor AS c(ticker,last_day) VALUES(?,?)
            ON CONFLICT(ticker) DO UPDATE SET last_day=excluded.last_day, acknowledged_at=now()
            WHERE excluded.last_day>=c.last_day
            """)
                .param(ticker.name())
                .param(day)
                .update();
    }
}
