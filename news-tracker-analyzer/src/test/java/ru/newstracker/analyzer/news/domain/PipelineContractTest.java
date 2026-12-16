package ru.newstracker.analyzer.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import ru.newstracker.analyzer.market.domain.*;
import tools.jackson.databind.ObjectMapper;

class PipelineContractTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void articleAndMinuteWindowReferToTheSamePublication() {
        var article =
                json.readValue(
                        """
    {"id":"9751032d-0b7b-3d59-a53b-4b85db329991","ticker":"SBER","source":"Интерфакс",
    "title":"Сбербанк","url":"https://www.interfax.ru/business/824351","publishedAt":"2022-02-24T19:46:00Z"}
    """,
                        ArticleEvent.class);
        var batch =
                json.readValue(
                        """
    {"ticker":"SBER","interval":"MINUTE","asOf":"2022-02-25T13:45:00Z",
    "articleId":"9751032d-0b7b-3d59-a53b-4b85db329991","bars":[
      {"start":"2022-02-25T10:00:00","open":100,"high":101,"low":99,"close":100.5,"volume":200}]}
    """,
                        CandleBatch.class);
        assertEquals(article.id(), batch.articleId());
        assertEquals(article.ticker(), batch.ticker());
        assertEquals(CandleBatch.Interval.MINUTE, batch.interval());
        assertEquals(10, batch.bars().getFirst().start().getHour());
    }
}
