package ru.newstracker.scrapper.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IssuerTest {
    @ParameterizedTest
    @CsvSource({
        "SBER,Набсовет Сбера предложил дивиденды",
        "YDEX,Сделка с Яндексом",
        "T,Т‑Технологии опубликовали отчёт",
        "RAGR,Дело Русагро",
        "GAZP,Котировки «Газпрома»",
        "MTSS,Акционеры МТС",
        "PLZL,Результаты Полюса",
        "T,ТКС Холдинг",
        "T,В Т-Банке"
    })
    void recognizesIssuer(Issuer issuer, String title) {
        assertTrue(issuer.matches(title));
    }

    @Test
    void rejectsFalsePositives() {
        assertFalse(Issuer.GAZP.matches("Газпромбанк выплатил купоны"));
        assertFalse(Issuer.GAZP.matches("Газпром нефть открыла новое месторождение"));
        assertFalse(Issuer.MTSS.matches("МТС Банк приобрёл акции"));
        assertFalse(Issuer.T.matches("AT&T"));
        assertFalse(Issuer.SBER.matches("Долгосрочные сбережения"));
    }

    @Test
    void sameUrlCanAffectTwoIssuers() {
        var article =
                new Article(
                        "RSS", "МТС и Сбер", URI.create("https://example.com/42"), Instant.EPOCH);
        var first = ArticleEvent.of(Issuer.SBER, article);
        assertEquals(first.id(), ArticleEvent.of(Issuer.SBER, article).id());
        assertNotEquals(first.id(), ArticleEvent.of(Issuer.MTSS, article).id());
    }
}
