package ru.newstracker.scrapper.reports.application;

import static org.junit.jupiter.api.Assertions.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.net.URI;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.reports.domain.ReportEvent;

class ReportCollectionTest {
    private static class Inbox implements ReportInbox {
        String hash = "v1";

        public List<String> files() {
            return List.of("MTSS-H1-2026.json");
        }

        public Entry read(String file) {
            return new Entry(
                    file,
                    hash,
                    () ->
                            new ReportEvent(
                                    "MTSS",
                                    "H1",
                                    2026,
                                    BigDecimal.TEN,
                                    URI.create("https://example.org")));
        }
    }

    @Test
    void remembersOnlyAcknowledgedContentAndResendsCorrections() {
        var inbox = new Inbox();
        var progress = new HashMap<String, String>();
        var cursor =
                new ReportCursor() {
                    public boolean seen(String file, String hash) {
                        return hash.equals(progress.get(file));
                    }

                    public void acknowledge(String file, String hash) {
                        progress.put(file, hash);
                    }
                };
        var registry = new SimpleMeterRegistry();
        new ReportCollection(
                        cursor,
                        inbox,
                        r -> {
                            throw new IllegalStateException();
                        },
                        registry)
                .collect();
        assertTrue(progress.isEmpty());
        var output = new ArrayList<ReportEvent>();
        var service = new ReportCollection(cursor, inbox, output::add, registry);
        service.collect();
        service.collect();
        assertEquals(1, output.size());
        inbox.hash = "v2";
        service.collect();
        assertEquals(2, output.size());
    }
}
