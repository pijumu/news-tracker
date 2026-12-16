package ru.newstracker.scrapper.reports.source;

import java.io.*;
import java.math.BigDecimal;
import java.net.URI;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.reports.application.ReportInbox;
import ru.newstracker.scrapper.reports.domain.ReportEvent;
import tools.jackson.databind.ObjectMapper;

@Component
class FileInbox implements ReportInbox {
    private record Manifest(
            String ticker, String period, int year, URI url, BigDecimal value, PdfTable pdf) {
        ReportEvent parse(byte[] data) {
            if ((value == null) == (pdf == null))
                throw new IllegalArgumentException("Specify either pdf or value");
            return new ReportEvent(
                    ticker, period, year, pdf == null ? value : pdf.extract(data), url);
        }
    }

    private final Path folder;
    private final ObjectMapper json;

    FileInbox(@Value("${tracker.reports:/reports}") String directory, ObjectMapper json) {
        this.folder = Path.of(directory).toAbsolutePath().normalize();
        this.json = json;
    }

    public List<String> files() {
        if (!Files.isDirectory(folder)) return List.of();
        try (var paths = Files.list(folder)) {
            return paths.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Entry read(String file) {
        try {
            var definition = load(file, 65536);
            var input = json.readValue(definition, Manifest.class);
            var pdf =
                    input.pdf() == null ? new byte[0] : load(input.pdf().file(), 32 * 1024 * 1024);
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(definition);
            var hash = HexFormat.of().formatHex(digest.digest(pdf));
            return new Entry(file, hash, () -> input.parse(pdf));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private byte[] load(String filename, int max) throws IOException {
        var path = folder.resolve(filename).normalize();
        if (!folder.equals(path.getParent())
                || !Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)
                || Files.size(path) > max)
            throw new IllegalArgumentException("Missing or invalid inbox file");
        try (var input = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
            var bytes = input.readNBytes(max + 1);
            if (bytes.length > max) throw new IllegalArgumentException("File too large");
            return bytes;
        }
    }
}
