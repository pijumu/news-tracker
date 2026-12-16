package ru.newstracker.scrapper.news.domain;

import java.net.URI;
import java.time.Instant;

public record Article(String source, String title, URI url, Instant publishedAt) {
    public Article {
        if (title.isBlank()
                || url.getHost() == null
                || !("http".equalsIgnoreCase(url.getScheme())
                        || "https".equalsIgnoreCase(url.getScheme()))) {
            throw new IllegalArgumentException("Invalid article");
        }
    }
}
