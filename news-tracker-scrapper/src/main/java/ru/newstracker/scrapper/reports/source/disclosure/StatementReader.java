package ru.newstracker.scrapper.reports.source.disclosure;

import static ru.newstracker.scrapper.reports.domain.Filing.Issuer.GAZP;
import static ru.newstracker.scrapper.reports.domain.Filing.Period.FY;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import ru.newstracker.scrapper.reports.domain.Filing;
import ru.newstracker.scrapper.reports.domain.ReportEvent;

final class StatementReader {
    private StatementReader() {}

    static ReportEvent read(Filing filing, byte[] pdf) {
        try (var document = Loader.loadPDF(pdf)) {
            var text = new PDFTextStripper();
            text.setSortByPosition(true);
            text.setWordSeparator("|");
            text.setPageEnd("\f");
            // Gazprom's annual statement may be a scan. The sales note has a text layer.
            text.setEndPage(filing.issuer() == GAZP && filing.period() == FY ? 65 : 16);
            return parse(filing, text.getText(document));
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    static ReportEvent parse(Filing filing, String document) {
        var pages = document.toLowerCase(Locale.ROOT).replace('ё', 'е').split("\f");
        if (pages.length < 2) throw new IllegalArgumentException("No statement pages");
        verifyCover(filing, flatten(pages[0]));
        var layout = StatementRow.forFiling(filing);
        BigDecimal value = null;
        for (int i = 1; i < pages.length; i++) {
            var page = pages[i];
            var header = flatten(page.substring(0, Math.min(page.length(), 600)));
            if (!layout.matches(header, filing)) continue;
            for (var line : page.lines().toList()) {
                var result = layout.amount(line);
                if (result.isEmpty()) continue;
                if (value != null && value.compareTo(result.get()) != 0)
                    throw new IllegalArgumentException("Ambiguous statement row");
                value = result.get();
            }
        }
        if (value == null)
            throw new IllegalArgumentException(
                    "Expected statement row missing for " + filing.key());
        return new ReportEvent(
                filing.issuer().name(), filing.period().name(), filing.year(), value, filing.url());
    }

    private static String flatten(String text) {
        return text.replace('|', ' ').replaceAll("(?U)\\s+", " ").strip();
    }

    private static void verifyCover(Filing filing, String cover) {
        int year = filing.year();
        boolean date =
                filing.period() == FY
                        ? cover.contains("31 декабря " + year)
                                || cover.contains("за " + year + " год")
                        : cover.contains("30 июня " + year);
        if (!date
                || !cover.contains("консолидированн")
                || !cover.replaceAll("[^а-я«»]", "")
                        .contains("«" + filing.issuer().nameOnCover() + "»"))
            throw new IllegalArgumentException("Unexpected cover for " + filing.key());
    }
}
