package ru.newstracker.analyzer.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import ru.newstracker.analyzer.market.domain.Company;
import tools.jackson.databind.json.JsonMapper;

class ArticleEventTest {
    @Test
    void readsVersionOneWireFormat() {
        var payload =
                """
            {"id":"9751032d-0b7b-3d59-a53b-4b85db329991","ticker":"SBER",
             "source":"Интерфакс","title":"Сбер","url":"https://www.interfax.ru/business/824351",
             "publishedAt":"2022-02-24T19:46:00Z"}
            """;
        var event = new JsonMapper().readValue(payload, ArticleEvent.class);
        assertEquals(Company.SBER, event.ticker());
        assertEquals(19, event.publishedAt().atOffset(java.time.ZoneOffset.UTC).getHour());
    }
}
