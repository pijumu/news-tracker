package ru.newstracker.analyzer.market.storage;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.newstracker.analyzer.market.domain.*;

@Repository
public class CandleRepository {
    private final JdbcTemplate db;

    public CandleRepository(JdbcTemplate db) {
        this.db = db;
    }

    public Map<Company, Long> sizes() {
        var values = new EnumMap<Company, Long>(Company.class);
        db.query(
                "SELECT ticker,count(*) FROM candles GROUP BY ticker",
                rs -> {
                    values.put(Company.valueOf(rs.getString(1)), rs.getLong(2));
                });
        return values;
    }

    @Transactional
    public void save(Company company, List<Candle> candles, Instant asOf) {
        db.batchUpdate(
                """
            INSERT INTO candles(ticker,trading_day,opening,high,low,closing,volume,as_of) VALUES(?,?,?,?,?,?,?,?)
            ON CONFLICT(ticker,trading_day) DO UPDATE SET opening=excluded.opening,
                high=excluded.high,low=excluded.low,closing=excluded.closing,volume=excluded.volume,as_of=excluded.as_of
            WHERE candles.as_of <= excluded.as_of
            """,
                candles,
                250,
                (ps, c) -> {
                    ps.setString(1, company.name());
                    ps.setObject(2, c.start().toLocalDate());
                    ps.setBigDecimal(3, c.open());
                    ps.setBigDecimal(4, c.high());
                    ps.setBigDecimal(5, c.low());
                    ps.setBigDecimal(6, c.close());
                    ps.setLong(7, c.volume());
                    ps.setTimestamp(8, Timestamp.from(asOf));
                });
    }

    @Transactional
    public void intraday(CandleBatch batch) {
        db.batchUpdate(
                """
            INSERT INTO intraday(ticker,traded_at,closing,as_of) VALUES(?,?,?,?)
            ON CONFLICT(ticker,traded_at) DO UPDATE SET closing=excluded.closing,as_of=excluded.as_of
            WHERE intraday.as_of<=excluded.as_of
            """,
                batch.bars(),
                250,
                (ps, bar) -> {
                    ps.setString(1, batch.ticker().name());
                    ps.setObject(2, bar.start());
                    ps.setBigDecimal(3, bar.close());
                    ps.setTimestamp(4, Timestamp.from(batch.asOf()));
                });
        db.update(
                "DELETE FROM intraday WHERE ticker=? AND traded_at < current_date-14",
                batch.ticker().name());
    }

    public List<PricePoint> intraday(Company company) {
        return db.query(
                "SELECT traded_at,closing FROM intraday WHERE ticker=? ORDER BY traded_at",
                (rs, i) ->
                        new PricePoint(
                                rs.getObject(1, java.time.LocalDateTime.class),
                                rs.getBigDecimal(2)),
                company.name());
    }

    public Optional<BigDecimal> previousClose(Company company, LocalDate day) {
        return db
                .query(
                        """
            SELECT closing FROM candles WHERE ticker=? AND trading_day < ? AND trading_day >= ?
            ORDER BY trading_day DESC LIMIT 1
            """,
                        (rs, i) -> rs.getBigDecimal(1),
                        company.name(),
                        day,
                        day.minusDays(10))
                .stream()
                .findFirst();
    }

    public List<Candle> series(Company company) {
        return db.query(
                """
            SELECT trading_day, opening, high, low, closing, volume FROM candles
            WHERE ticker=? ORDER BY trading_day
            """,
                (rs, i) ->
                        new Candle(
                                rs.getDate(1).toLocalDate().atStartOfDay(),
                                rs.getBigDecimal(2),
                                rs.getBigDecimal(3),
                                rs.getBigDecimal(4),
                                rs.getBigDecimal(5),
                                rs.getLong(6)),
                company.name());
    }

    public Map<Company, List<DailyClose>> recent() {
        var series = new EnumMap<Company, List<DailyClose>>(Company.class);
        db.query(
                """
            SELECT c.ticker, p.trading_day, p.closing
              FROM (SELECT DISTINCT ticker FROM candles) AS c
              CROSS JOIN LATERAL (
                 SELECT trading_day, closing FROM candles
                 WHERE ticker=c.ticker ORDER BY trading_day DESC LIMIT 28
              ) AS p
             ORDER BY c.ticker, p.trading_day
            """,
                rs -> {
                    var company = Company.valueOf(rs.getString(1));
                    series.computeIfAbsent(company, key -> new ArrayList<>())
                            .add(new DailyClose(rs.getDate(2).toLocalDate(), rs.getBigDecimal(3)));
                });
        return series;
    }
}
