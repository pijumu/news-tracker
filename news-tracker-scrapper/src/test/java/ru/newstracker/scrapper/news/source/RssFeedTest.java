package ru.newstracker.scrapper.news.source;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RssFeedTest {
    private final RssFeed feed = new RssFeed("Лента", URI.create("https://example.org/rss"), null);

    @Test
    void skipsInvalidItemsAndNormalizesTrackingLinks() {
        var rss =
                """
            <rss><channel>
            <item><title>no link</title></item>
            <item><title><![CDATA[МТС & Сбер]]></title>
            <link>https://example.org/post?utm_source=rss&amp;utm_medium=feed</link>
            <pubDate>Wed, 16 Dec 2026 18:06:26 +0300</pubDate></item>
            <item><link>javascript:void(0)</link><title>bad</title>
            <pubDate>Wed, 16 Dec 2026 18:06:26 +0300</pubDate></item>
            </channel></rss>
            """;
        var articles = feed.parse(rss.getBytes(StandardCharsets.UTF_8));
        assertEquals(1, articles.size());
        var article = articles.getFirst();
        assertEquals("МТС & Сбер", article.title());
        assertEquals("https://example.org/post", article.url().toString());
        assertEquals(Instant.parse("2026-12-16T15:06:26Z"), article.publishedAt());
    }

    @Test
    void disallowsDtd() {
        assertThrows(
                IllegalArgumentException.class,
                () -> feed.parse("<!DOCTYPE rss><rss/>".getBytes()));
    }
}
