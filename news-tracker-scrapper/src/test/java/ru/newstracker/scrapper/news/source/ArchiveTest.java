package ru.newstracker.scrapper.news.source;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.news.domain.Issuer;

class ArchiveTest {
    @Test
    void everyHistoricalEventHasAnIssuerAndUniqueSource() throws Exception {
        var archive = new Archive();
        var seen = new HashSet<String>();
        var tickers = EnumSet.noneOf(Issuer.class);
        for (var article : archive.fetch()) {
            var matches =
                    Arrays.stream(Issuer.values()).filter(c -> c.matches(article.title())).toList();
            assertFalse(matches.isEmpty(), article.title());
            tickers.addAll(matches);
            assertTrue(seen.add(article.url().toString()), article.url().toString());
        }
        assertEquals(EnumSet.allOf(Issuer.class), tickers);
    }
}
