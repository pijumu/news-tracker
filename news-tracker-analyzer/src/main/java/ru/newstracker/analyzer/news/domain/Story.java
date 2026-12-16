package ru.newstracker.analyzer.news.domain;

import java.net.URI;
import java.time.Instant;
import java.util.*;
import ru.newstracker.analyzer.market.domain.Company;

public record Story(
        String source,
        String title,
        URI url,
        Instant publishedAt,
        Set<Company> mentions,
        int attempt) {
    public ArticleEvent assign(Company ticker) {
        var key = ticker.name() + "|" + url;
        return new ArticleEvent(
                UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                ticker,
                source,
                title,
                url,
                publishedAt);
    }

    public static int priority(ArticleEvent item) {
        if (item.source().equals("Банк России · ставка")) return 100;
        if (item.ticker() != null) return 60;
        if (Category.classify(item.title()) == Category.MACRO) return 50;
        return 10;
    }
}
