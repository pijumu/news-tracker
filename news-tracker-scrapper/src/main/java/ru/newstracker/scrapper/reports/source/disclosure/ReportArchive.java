package ru.newstracker.scrapper.reports.source.disclosure;

import java.io.*;
import java.util.*;
import java.util.zip.ZipInputStream;
import org.apache.commons.compress.archivers.sevenz.SevenZFile;

final class ReportArchive {
    private static final int MAX_BYTES = 32 * 1024 * 1024;

    private ReportArchive() {}

    static byte[] pdf(byte[] data) {
        try {
            if (data.length < 5) throw new IllegalArgumentException("Empty filing");
            if (data[0] == 'P' && data[1] == 'K') return unzip(data);
            if (data[0] == '7' && data[1] == 'z') return sevenZip(data);
            return verified(data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // Only read one PDF, never extract file paths or recursively expand archives.
    private static byte[] unzip(byte[] data) throws IOException {
        try (var zip =
                new ZipInputStream(
                        new ByteArrayInputStream(data),
                        java.nio.charset.Charset.forName("IBM866"))) {
            var entry = zip.getNextEntry();
            if (entry == null || entry.isDirectory())
                throw new IllegalArgumentException("Expected a PDF entry");
            byte[] pdf = verified(zip.readNBytes(MAX_BYTES + 1));
            if (zip.getNextEntry() != null)
                throw new IllegalArgumentException("Ambiguous report archive");
            return pdf;
        }
    }

    private static byte[] sevenZip(byte[] data) throws IOException {
        try (var archive =
                SevenZFile.builder().setByteArray(data).setMaxMemoryLimitKiB(64 * 1024).get()) {
            var entry = archive.getNextEntry();
            if (entry == null
                    || entry.isDirectory()
                    || entry.getSize() <= 0
                    || entry.getSize() > MAX_BYTES)
                throw new IllegalArgumentException("Invalid 7z entry");
            var bytes = new byte[(int) entry.getSize()];
            int pos = 0;
            while (pos < bytes.length) {
                int n = archive.read(bytes, pos, bytes.length - pos);
                if (n <= 0) throw new EOFException("Incomplete report");
                pos += n;
            }
            if (archive.getNextEntry() != null)
                throw new IllegalArgumentException("Ambiguous report archive");
            return verified(bytes);
        }
    }

    private static byte[] verified(byte[] data) {
        if (data.length < 5
                || data.length > MAX_BYTES
                || data[0] != '%'
                || data[1] != 'P'
                || data[2] != 'D'
                || data[3] != 'F'
                || data[4] != '-') throw new IllegalArgumentException("Invalid PDF");
        return data;
    }
}
