package ru.newstracker.scrapper.news.source;

import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.NewsArchive;
import ru.newstracker.scrapper.news.domain.Article;

@Component
public record DatedArchive(HttpClient http) implements NewsArchive {
    private static final String INTERFAX = "Интерфакс";
    private static final String KOMMERSANT = "Коммерсантъ";
    private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
    private static final DateTimeFormatter RUSSIAN =
            DateTimeFormatter.ofPattern("dd.MM.uuuu, HH:mm");

    public boolean supports(String source) {
        return source.equals(INTERFAX) || source.equals(KOMMERSANT);
    }

    public Page between(String source, Instant from, Instant through) {
        var items = new ArrayList<Article>();
        boolean complete = true;
        var lastDay = through.atZone(MSK).toLocalDate();
        for (var day = from.atZone(MSK).toLocalDate();
                !day.isAfter(lastDay);
                day = day.plusDays(1)) {
            var page = day(source, day);
            var oldest = page.articles().stream().map(Article::publishedAt).min(Instant::compareTo);
            if (!page.complete()
                    && (source.equals(INTERFAX) || oldest.map(t -> t.isAfter(from)).orElse(true)))
                complete = false;
            for (var item : page.articles())
                if (!item.publishedAt().isBefore(from) && !item.publishedAt().isAfter(through))
                    items.add(item);
        }
        return new Page(items, complete);
    }

    private Page day(String source, LocalDate day) {
        if (source.equals(KOMMERSANT))
            return parse(source, day, read("https://www.kommersant.ru/archive/news/day/" + day));
        var root = "https://www.interfax.ru/news/" + day.toString().replace('-', '/') + "/";
        var first = read(root);
        var page = parse(source, day, first);
        var items = new ArrayList<>(page.articles());
        boolean complete = page.complete();
        int last = lastPage(first);
        for (int number = 2; number <= Math.min(20, last); number++) {
            var html = read(root + "page_" + number);
            var next = parse(source, day, html);
            last = Math.max(last, lastPage(html));
            items.addAll(next.articles());
            complete &= next.complete();
        }
        return new Page(items, complete && last <= 20);
    }

    static int lastPage(String html) {
        return Jsoup.parse(html).select(".pages a[href]").stream()
                .map(link -> link.text().trim())
                .filter(text -> text.matches("[0-9]{1,4}"))
                .mapToInt(Integer::parseInt)
                .max()
                .orElse(1);
    }

    private String read(String url) {
        var request =
                HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(12)).build();
        return new String(FeedDownload.get(http, request), StandardCharsets.UTF_8);
    }

    static Page parse(String source, LocalDate day, String html) {
        var items = new ArrayList<Article>();
        boolean interfax = source.equals(INTERFAX);
        var page =
                Jsoup.parse(
                        html, interfax ? "https://www.interfax.ru" : "https://www.kommersant.ru");
        for (var item : page.select(interfax ? "div[data-id]" : ".uho__text")) {
            var time = item.selectFirst(interfax ? "span" : ".uho__tag");
            var link = item.selectFirst(interfax ? "a[href]:has(h3)" : "h2 a.uho__link[href]");
            if (time == null || link == null || link.text().isBlank()) continue;
            var timestamp =
                    interfax
                            ? day.atTime(LocalTime.parse(time.text()))
                            : LocalDateTime.parse(time.text(), RUSSIAN);
            if (!timestamp.toLocalDate().equals(day)) continue;
            items.add(
                    new Article(
                            source,
                            link.text(),
                            URI.create(link.absUrl("href")),
                            timestamp.atZone(MSK).toInstant()));
        }
        return new Page(
                items, !items.isEmpty() && page.select(".js-archive-more-button").isEmpty());
    }
}
