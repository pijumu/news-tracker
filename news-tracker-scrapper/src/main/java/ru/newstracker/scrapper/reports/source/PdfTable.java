package ru.newstracker.scrapper.reports.source;

import java.io.*;
import java.math.*;
import java.util.*;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;

public record PdfTable(String file, int page, String row, int column, int divisor, String decimal) {
    public PdfTable {
        if (page < 1
                || row == null
                || row.isBlank()
                || column < 1
                || divisor < 1
                || !Set.of(".", ",").contains(decimal))
            throw new IllegalArgumentException("Invalid PDF coordinates");
    }

    BigDecimal extract(byte[] bytes) {
        try (var doc = Loader.loadPDF(bytes)) {
            if (page > doc.getNumberOfPages()) throw new IllegalArgumentException("Missing page");
            var text = new PDFTextStripper();
            text.setStartPage(page);
            text.setEndPage(page);
            text.setSortByPosition(true);
            return parse(text.getText(doc));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    BigDecimal parse(String text) {
        var rows =
                text.lines()
                        .map(s -> s.replaceAll("(?U)\\s+", " ").strip())
                        .filter(s -> s.startsWith(row + " "))
                        .map(s -> s.substring(row.length() + 1))
                        .filter(s -> s.matches("[-()0-9., ]+"))
                        .toList();
        if (rows.size() != 1) throw new IllegalArgumentException("Expected one numeric row");
        var fields = rows.getFirst().split(" ");
        if (fields.length < column) throw new IllegalArgumentException("Missing value column");
        var amount = fields[column - 1].replace("(", "-").replace(")", "");
        var grouped = decimal.equals(".") ? "," : "\\.";
        var separator = java.util.regex.Pattern.quote(decimal);
        var numeric =
                "-?(?:[0-9]+|[0-9]{1,3}(?:" + grouped + "[0-9]{3})+)(?:" + separator + "[0-9]+)?";
        if (!amount.matches(numeric))
            throw new IllegalArgumentException("Ambiguous decimal separators");
        var number = amount.replaceAll(grouped, "").replace(',', '.');
        return new BigDecimal(number)
                .divide(BigDecimal.valueOf(divisor), 9, RoundingMode.HALF_UP)
                .stripTrailingZeros();
    }
}
