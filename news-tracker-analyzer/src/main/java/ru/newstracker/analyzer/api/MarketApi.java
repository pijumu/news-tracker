package ru.newstracker.analyzer.api;

import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ru.newstracker.analyzer.market.application.PriceService;
import ru.newstracker.analyzer.market.application.ReportService;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.market.domain.PricePoint;
import ru.newstracker.analyzer.news.application.NewsService;
import ru.newstracker.analyzer.news.domain.*;

@RestController
@RequestMapping("/api")
class MarketApi {
    private final PriceService prices;
    private final ReportService reports;
    private final NewsService news;

    MarketApi(PriceService prices, NewsService news, ReportService reports) {
        this.reports = reports;
        this.prices = prices;
        this.news = news;
    }

    @GetMapping("/hello")
    String hello() {
        return "Hello, News Tracker!";
    }

    @GetMapping(value = "/companies", produces = "application/json")
    String companies() {
        return prices.quotes();
    }

    @GetMapping(value = "/companies/{ticker}/candles", produces = "application/json")
    String candles(@PathVariable Company ticker) {
        return prices.series(ticker);
    }

    @GetMapping("/companies/{ticker}/reports")
    ReportService.Series reports(@PathVariable Company ticker) {
        return reports.series(ticker);
    }

    @GetMapping("/companies/{ticker}/intraday")
    List<PricePoint> intraday(@PathVariable Company ticker) {
        return prices.intraday(ticker);
    }

    @GetMapping("/companies/{ticker}/news")
    List<Item> articles(
            @PathVariable Company ticker,
            @RequestParam(defaultValue = "ALL") Filter filter,
            @RequestParam(required = false) UUID before) {
        return news.list(ticker, filter, before);
    }

    @PutMapping("/bookmarks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void save(@PathVariable UUID id) {
        news.save(id);
    }

    @DeleteMapping("/bookmarks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable UUID id) {
        news.remove(id);
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    void unavailable() {}
}
