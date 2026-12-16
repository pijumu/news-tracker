package ru.newstracker.scrapper.news.source;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class ArchivePagingTest {
    @Test
    void readsNumberedInterfaxPagesOnly() {
        var html =
                "<div class='pages'><a class='active'>1</a><a href='/news/page_2'>2</a><a href='/news/page_4'>4</a></div>";
        assertEquals(4, DatedArchive.lastPage(html));
        assertEquals(1, DatedArchive.lastPage("<div>No further pages</div>"));
    }
}
