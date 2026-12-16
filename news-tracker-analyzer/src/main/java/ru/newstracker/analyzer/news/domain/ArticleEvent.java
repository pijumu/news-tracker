package ru.newstracker.analyzer.news.domain;

import java.net.URI;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import ru.newstracker.analyzer.market.domain.Company;

public record ArticleEvent(
        UUID id, Company ticker, String source, String title, URI url, Instant publishedAt) {
    public ArticleEvent {
        if (id == null
                || publishedAt == null
                || source == null
                || title == null
                || title.isBlank()
                || url == null
                || url.getHost() == null
                || !Set.of("http", "https").contains(url.getScheme()))
            throw new IllegalArgumentException("Invalid article");
    }
}
