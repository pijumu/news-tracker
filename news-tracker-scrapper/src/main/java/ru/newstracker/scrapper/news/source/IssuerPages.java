package ru.newstracker.scrapper.news.source;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.*;
import java.util.ArrayList;
import java.util.List;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.Feed;
import ru.newstracker.scrapper.news.domain.Article;

@Component
public class IssuerPages implements Feed {
    private static final Logger log = LoggerFactory.getLogger(IssuerPages.class);
    private static final String SITE = "https://www.interfax.ru";
    private static final List<String> TAGS =
            List.of("Сбербанк", "Яндекс", "Т-Технологии", "Русагро", "Газпром", "МТС", "Полюс");
    private final HttpClient http;
    private final Clock clock;
    private Instant nextRefresh = Instant.MIN;

    public IssuerPages(HttpClient http, Clock clock) {
        this.http = http;
        this.clock = clock;
    }

    public String name() {
        return "Интерфакс · компании";
    }

    public List<Article> fetch() {
        if (clock.instant().isBefore(nextRefresh)) return List.of();
        var articles = new ArrayList<Article>();
        for (String tag : TAGS) {
            try {
                var request =
                        HttpRequest.newBuilder(URI.create(SITE + "/tags/" + tag + "/"))
                                .timeout(Duration.ofSeconds(10))
                                .build();
                var html = FeedDownload.get(http, request);
                articles.addAll(parse(html));
            } catch (RuntimeException e) {
                log.warn("Cannot read Interfax tag {}: {}", tag, e.getMessage());
            }
        }
        if (articles.isEmpty()) throw new IllegalStateException("No issuer pages available");
        nextRefresh = clock.instant().plus(Duration.ofMinutes(30));
        return articles;
    }

    List<Article> parse(byte[] html) {
        var page = Jsoup.parse(new String(html, java.nio.charset.StandardCharsets.UTF_8), SITE);
        List<Article> articles = new ArrayList<>();
        for (var item : page.select(".sPageResult > div")) {
            var time = item.selectFirst("time[datetime]");
            var link = item.selectFirst("h3 a[href]");
            if (time == null || link == null || link.text().isBlank()) continue;
            try {
                var url = URI.create(link.absUrl("href"));
                if (!"www.interfax.ru".equals(url.getHost())) continue;
                var published =
                        LocalDateTime.parse(time.attr("datetime"))
                                .atZone(ZoneId.of("Europe/Moscow"))
                                .toInstant();
                if (!published.isBefore(Instant.parse("2022-01-01T00:00:00Z"))
                        && !published.isAfter(clock.instant()))
                    articles.add(new Article(name(), link.text(), url, published));
            } catch (IllegalArgumentException | DateTimeException e) {
                log.warn("Skipping malformed tag entry {}", link.attr("href"));
            }
        }
        return articles;
    }
}
