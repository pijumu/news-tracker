package ru.newstracker.analyzer.market.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import ru.newstracker.analyzer.market.domain.*;
import ru.newstracker.analyzer.market.storage.*;
import ru.newstracker.analyzer.support.DatabaseRetry;

@Service
public class PriceService {
    private final CandleRepository prices;

    private final QuoteCache cache;
    private final DatabaseRetry retry;

    public PriceService(CandleRepository prices, QuoteCache cache, DatabaseRetry retry) {
        this.prices = prices;

        this.cache = cache;
        this.retry = retry;
    }

    public void receive(CandleBatch batch) {
        if (batch.interval() == CandleBatch.Interval.INTRADAY) prices.intraday(batch);
        else prices.save(batch.ticker(), batch.bars(), batch.asOf());
    }

    public Optional<BigDecimal> previousClose(Company ticker, LocalDate before) {
        return prices.previousClose(ticker, before);
    }

    public String quotes() {
        return cache.get("quotes", () -> retry.call(this::latestQuotes));
    }

    private List<Quote> latestQuotes() {
        var recent = prices.recent();
        return Arrays.stream(Company.values())
                .map(c -> Quote.of(c, recent.getOrDefault(c, List.of())))
                .toList();
    }

    public List<PricePoint> intraday(Company ticker) {
        return retry.call(() -> prices.intraday(ticker));
    }

    public String series(Company ticker) {
        return cache.get("candles:" + ticker, () -> retry.call(() -> prices.series(ticker)));
    }
}
