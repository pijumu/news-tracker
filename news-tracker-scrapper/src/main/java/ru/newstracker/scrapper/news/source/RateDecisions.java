package ru.newstracker.scrapper.news.source;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.Feed;
import ru.newstracker.scrapper.news.domain.Article;

@Component
public record RateDecisions(HttpClient http) implements Feed {
    private static final URI CALENDAR =
            URI.create("https://www.cbr.ru/dkp/mp_dec/decision_key_rate/");
    private static final Pattern FILE =
            Pattern.compile("(?i)^/press/pr/[?]file=(\\d{8}_\\d{6})key[.]htm$");
    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("ddMMuuuu_HHmmss");

    public String name() {
        return "Банк России · ставка";
    }

    public List<Article> fetch() {
        var request = HttpRequest.newBuilder(CALENDAR).timeout(Duration.ofSeconds(12)).build();
        return parse(new String(FeedDownload.get(http, request), StandardCharsets.UTF_8));
    }

    List<Article> parse(String html) {
        var articles = new ArrayList<Article>();
        for (var link : Jsoup.parse(html).select("a[href]")) {
            var match = FILE.matcher(link.attr("href"));
            if (!match.matches()) continue;
            var at =
                    LocalDateTime.parse(match.group(1), TIMESTAMP)
                            .atZone(ZoneId.of("Europe/Moscow"))
                            .toInstant();
            if (at.isBefore(Instant.parse("2022-01-01T00:00:00Z"))) continue;
            articles.add(new Article(name(), link.text(), CALENDAR.resolve(link.attr("href")), at));
        }
        if (articles.isEmpty()) throw new IllegalArgumentException("No CBR decisions in calendar");
        return articles;
    }
}
