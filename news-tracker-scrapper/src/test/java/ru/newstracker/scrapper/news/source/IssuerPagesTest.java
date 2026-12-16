package ru.newstracker.scrapper.news.source;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.time.*;
import org.junit.jupiter.api.Test;

class IssuerPagesTest {
    @Test
    void extractsLocalTimeAndIgnoresUntrustedOrFutureItems() {
        var source =
                new IssuerPages(
                        null, Clock.fixed(Instant.parse("2026-03-04T12:00:00Z"), ZoneOffset.UTC));
        var rows =
                source.parse(
                        """
       <div class="sPageResult">
        <div><time datetime="2026-03-04T14:00"></time><h3><a href="/business/1">Сбер &amp; МТС</a></h3></div>
        <div><time datetime="2026-03-04T16:00"></time><h3><a href="/business/2">Будущее</a></h3></div>
        <div><time datetime="2026-03-04T12:00"></time><h3><a href="https://example.org">Реклама</a></h3></div>
       </div>
    """
                                .getBytes(StandardCharsets.UTF_8));
        assertEquals(1, rows.size());
        assertEquals("Сбер & МТС", rows.getFirst().title());
        assertEquals(Instant.parse("2026-03-04T11:00:00Z"), rows.getFirst().publishedAt());
    }
}
