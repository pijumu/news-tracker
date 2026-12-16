package ru.newstracker.scrapper.reports.source;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class PdfTableTest {
    private final PdfTable layout = new PdfTable("test.pdf", 7, "Выручка", 2, 1000, ".");

    @Test
    void selectsAValueInMillionsAfterNoteNumber() {
        assertEquals(
                new BigDecimal("414.729"),
                layout.parse("Выручка от услуг 386,385 347,053\nВыручка   4    414,729   370,906"));
    }

    @Test
    void ambiguousRowsAndWrongDecimalSeparatorFailClosed() {
        assertThrows(
                IllegalArgumentException.class,
                () -> layout.parse("Выручка 4 100,000\nВыручка 5 200,000"));
        assertThrows(IllegalArgumentException.class, () -> layout.parse("Выручка 4 120,12"));
    }
}
