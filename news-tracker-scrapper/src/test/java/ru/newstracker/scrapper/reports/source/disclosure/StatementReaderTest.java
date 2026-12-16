package ru.newstracker.scrapper.reports.source.disclosure;

import static org.junit.jupiter.api.Assertions.*;
import static ru.newstracker.scrapper.reports.domain.Filing.Issuer.*;
import static ru.newstracker.scrapper.reports.domain.Filing.Period.*;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import ru.newstracker.scrapper.reports.domain.Filing;

class StatementReaderTest {
    private static final Filing FILING = new Filing(YDEX, H1, 2026, 123);
    private static final String DATA =
            """
    МКПАО «ЯНДЕКС» Консолидированная отчетность 30 июня 2026 года
    \fКонсолидированный отчет о прибыли или убытке (в миллионах российских рублей)
    Три месяца, Шесть месяцев, Прим. 2026 2025 2026 2025
    Выручка |12 |386 308 |332 524 | |759 014 |639 026
    """;

    @Test
    void readsHalfYearRatherThanQuarterOrFootnote() {
        var event = StatementReader.parse(FILING, DATA);
        assertEquals("759.014", event.value().toPlainString());
        assertEquals(FILING.url(), event.url());
    }

    @Test
    void rejectsUnverifiedValues() {
        for (String text :
                List.of(
                        DATA.replace("ЯНДЕКС", "ЯНДЕКС ПЛЮС"),
                        DATA.replace("2026 2025", "2025 2026"),
                        DATA.replace("30 июня", "31 декабря"),
                        DATA.replace("Консолидированная", "Отдельная"),
                        DATA.replace("миллионах", "тысячах"),
                        DATA.replace(" |332 524", ""),
                        DATA.replace("Три месяца, Шесть месяцев", "Шесть месяцев, Три месяца"),
                        DATA + "Выручка |12 |386 308 |332 524 |759 999 |639 026")) {
            assertThrows(IllegalArgumentException.class, () -> StatementReader.parse(FILING, text));
        }
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = ';',
            value = {
                "SBER;FY;прибыль за год |  |1 705,9 |1 580,3;1705.9",
                "T;H1;прибыль за период |74,5 |39,5 |80,2 |46,7;74.5",
                "RAGR;H1;выручка |13 |183 039 298 |167 774 391;183.039",
                "GAZP;H1;17 |выручка от продаж |2 502 777 |2 181 |001 |5 301 |986 |4 989 693;5301.986",
                "GAZP;FY;итого выручка от продаж |9 770 671 |10 714 686;9770.671",
                "MTSS;FY;выручка |5,6 |807,186 |703,741;807.186",
                "PLZL;FY;итого выручка | |712 773 | |694 768;712.773"
            })
    void parsesIssuerConventions(
            Filing.Issuer issuer, Filing.Period period, String row, String expected) {
        var layout = StatementRow.forFiling(new Filing(issuer, period, 2025, 1));
        assertEquals(expected, layout.amount(row).orElseThrow().toPlainString());
    }
}
