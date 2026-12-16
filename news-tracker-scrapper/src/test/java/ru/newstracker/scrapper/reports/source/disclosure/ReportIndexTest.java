package ru.newstracker.scrapper.reports.source.disclosure;

import static org.junit.jupiter.api.Assertions.*;
import static ru.newstracker.scrapper.reports.domain.Filing.Issuer.YDEX;
import static ru.newstracker.scrapper.reports.domain.Filing.Period.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.reports.domain.Filing;

class ReportIndexTest {
    static final String LINK = "https://www.e-disclosure.ru/portal/FileLoad.ashx?Fileid=";
    static final LocalDate NOW = LocalDate.of(2026, 12, 16);

    private String catalog(String labels, String latest) {
        return """
     <table><tr class="header_row"><th></th><td></td>%s</tr>
     <tr field="report_url"><th></th><td></td><td><a href="%s11">старый</a></td><td>%s</td></tr></table>
    """
                .formatted(labels, LINK, latest);
    }

    @Test
    void selectsCompletedHalfYearOnly() {
        var html = catalog("<td>2026Q2</td><td>2026Q3</td>", "<a href='" + LINK + "12'></a>");
        assertEquals(
                new Filing(YDEX, H1, 2026, 11),
                ReportIndex.latest(YDEX, H1, NOW, html).orElseThrow());
        assertTrue(ReportIndex.latest(YDEX, H1, NOW.minusMonths(6), html).isEmpty());
    }

    @Test
    void neverFallsBackToStaleOrUntrustedLink() {
        var labels = "<td>2024</td><td>2025</td>";
        assertTrue(ReportIndex.latest(YDEX, FY, NOW, catalog(labels, "")).isEmpty());
        assertTrue(
                ReportIndex.latest(
                                YDEX,
                                FY,
                                NOW,
                                catalog(labels, "<a href='" + LINK + "12&url=other'></a>"))
                        .isEmpty());
        assertEquals(
                12,
                ReportIndex.latest(YDEX, FY, NOW, catalog(labels, "<a href='" + LINK + "12'></a>"))
                        .orElseThrow()
                        .documentId());
    }
}
