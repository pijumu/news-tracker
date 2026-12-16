package ru.newstracker.scrapper.reports.source.disclosure;

import static org.junit.jupiter.api.Assertions.*;

import java.io.*;
import java.util.Arrays;
import java.util.zip.*;
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry;
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile;
import org.apache.commons.compress.utils.SeekableInMemoryByteChannel;
import org.junit.jupiter.api.Test;

class ReportArchiveTest {
    @Test
    void acceptsOnlySinglePdf() throws IOException {
        assertArrayEquals("%PDF-example".getBytes(), ReportArchive.pdf(zip(1)));
        assertThrows(IllegalArgumentException.class, () -> ReportArchive.pdf(zip(2)));
        assertThrows(
                IllegalArgumentException.class,
                () -> ReportArchive.pdf("<html>Blocked</html>".getBytes()));
    }

    @Test
    void readsCompressedSevenZipWithinDictionaryLimit() throws IOException {
        var pdf = ("%PDF-" + "0".repeat(256 * 1024)).getBytes();
        var buffer = new SeekableInMemoryByteChannel();
        try (var archive = new SevenZOutputFile(buffer)) {
            var file = new SevenZArchiveEntry();
            file.setName("statement.pdf");
            archive.putArchiveEntry(file);
            archive.write(pdf);
            archive.closeArchiveEntry();
            archive.finish();
            assertArrayEquals(
                    pdf, ReportArchive.pdf(Arrays.copyOf(buffer.array(), (int) buffer.size())));
        }
    }

    private static byte[] zip(int count) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(bytes)) {
            for (int i = 1; i <= count; i++) {
                zip.putNextEntry(new ZipEntry("file" + i + ".pdf"));
                zip.write("%PDF-example".getBytes());
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }
}
