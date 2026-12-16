package ru.newstracker.scrapper.news.domain;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

public record ArticleEvent(
        UUID id, String ticker, String source, String title, URI url, Instant publishedAt) {
    public static ArticleEvent unassigned(Article article) {
        var id =
                UUID.nameUUIDFromBytes(
                        ("MARKET|" + article.url()).getBytes(StandardCharsets.UTF_8));
        return new ArticleEvent(
                id, null, article.source(), article.title(), article.url(), article.publishedAt());
    }

    public static ArticleEvent of(Issuer issuer, Article article) {
        var key = issuer.name() + "|" + article.url();
        return new ArticleEvent(
                UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)),
                issuer.name(),
                article.source(),
                article.title(),
                article.url(),
                article.publishedAt());
    }
}
