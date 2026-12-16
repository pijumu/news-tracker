package ru.newstracker.scrapper.reports.application;

import static org.junit.jupiter.api.Assertions.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.reports.domain.*;

class ReportDiscoveryTest {
    @Test
    void retriesFailedPublishSkipsAcknowledgedDocumentsAndPublishesNewRevisions() {
        var revision = new AtomicInteger(1);
        var extracts = new AtomicInteger();
        var source =
                new FilingSource() {
                    public Optional<Filing> latest(Filing.Issuer issuer, Filing.Period period) {
                        if (issuer == Filing.Issuer.SBER)
                            throw new IllegalStateException("unavailable");
                        return issuer == Filing.Issuer.T && period == Filing.Period.H1
                                ? Optional.of(new Filing(issuer, period, 2026, revision.get()))
                                : Optional.empty();
                    }

                    public ReportEvent extract(Filing filing) {
                        extracts.incrementAndGet();
                        return new ReportEvent("T", "H1", 2026, BigDecimal.TEN, filing.url());
                    }
                };
        var progress = new HashMap<String, String>();
        var cursor =
                new ReportCursor() {
                    public boolean seen(String key, String version) {
                        return version.equals(progress.get(key));
                    }

                    public void acknowledge(String key, String version) {
                        progress.put(key, version);
                    }
                };
        var attempts = new AtomicInteger();
        var job =
                new ReportDiscovery(
                        source,
                        cursor,
                        r -> {
                            if (attempts.incrementAndGet() == 1)
                                throw new IllegalStateException("broker unavailable");
                        },
                        new SimpleMeterRegistry());
        job.collect();
        assertTrue(progress.isEmpty());
        job.collect();
        job.collect();
        assertEquals(1, progress.size());
        assertEquals(2, extracts.get());
        revision.incrementAndGet();
        job.collect();
        assertEquals(3, attempts.get());
    }
}
