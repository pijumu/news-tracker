package ru.newstracker.scrapper.news.source;

import static org.junit.jupiter.api.Assertions.*;

import java.time.*;
import org.junit.jupiter.api.Test;

class DatedArchiveTest {
    @Test
    void localizesHeadlinesAndIdentifiesPartialArchive() {
        var day = LocalDate.of(2026, 12, 15);
        var inter =
                DatedArchive.parse(
                        "Интерфакс",
                        day,
                        "<div data-id='1'><span>23:57</span><a href='/business/1'><h3>Текст</h3></a></div>");
        assertEquals(
                Instant.parse("2026-12-15T20:57:00Z"), inter.articles().getFirst().publishedAt());
        var kom =
                DatedArchive.parse(
                        "Коммерсантъ",
                        day,
                        "<div class='uho__text'><p class='uho__tag'>15.12.2026, 23:56</p><h2><a class='uho__link' href='/doc/9'>МТС</a></h2></div><button class='js-archive-more-button'></button>");
        assertFalse(kom.complete());
        assertEquals("https://www.kommersant.ru/doc/9", kom.articles().getFirst().url().toString());
    }

    @Test
    void datesBankDecisionsFromReleaseName() {
        var rate =
                new RateDecisions(null)
                        .parse(
                                "<a href='/press/pr/?file=20122024_133000key.htm'>Ключевая ставка</a>");
        assertEquals(Instant.parse("2024-12-20T10:30:00Z"), rate.getFirst().publishedAt());
    }
}
