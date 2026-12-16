package ru.newstracker.analyzer.news.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CategoryTest {
    @ParameterizedTest
    @CsvSource({
        "CAPITAL,Яндекс объявил о продаже пакета акций",
        "CAPITAL,Yandex N.V. завершила выход из капитала Яндекса",
        "DIVIDEND,Набсовет Сбера предложил выплатить по 25 рублей на акцию",
        "DIVIDEND,Акционеры МТС одобрили выплату 35 рублей на акцию",
        "DEAL,МТС объявила о реорганизации корпоративной структуры",
        "DEAL,ТКС Холдинг предложил акционерам Росбанка объединить бизнес",
        "DEAL,Яндекс купит половину компании SolidSoft",
        "EXPANSION,Сбербанк планирует открыть ещё 12 отделений",
        "RISK,США объявили об ограничениях для Сбербанка",
        "RESULTS,Чистая прибыль Газпрома за квартал",
        "OTHER,Мосбиржа запустит торги мини-фьючерсами на акции Полюса",
        "OTHER,МТС поздравила сотрудников"
    })
    void recognizesCorporateEvents(Category category, String title) {
        assertEquals(category, Category.classify(title));
    }
}
