package ru.newstracker.scrapper.candles.application;

import static org.junit.jupiter.api.Assertions.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.candles.domain.*;

class CandleServiceTest {
    private static final Instant NOW = Instant.parse("2025-03-05T07:00:00Z");
    private static final LocalDate LAST = LocalDate.of(2025, 3, 4);
    private final List<LocalDate> requests = new ArrayList<>();
    private final Exchange exchange =
            new Exchange() {
                public List<Candle> daily(Company company, LocalDate from, LocalDate until) {
                    requests.add(from);
                    var p = BigDecimal.TEN;
                    return List.of(new Candle(LAST.atStartOfDay(), p, p, p, p, 10));
                }

                public List<Candle> intraday(Company company, LocalDate from, LocalDate until) {
                    return List.of();
                }

                public List<Candle> minutes(Company ticker, LocalDateTime from, LocalDate until) {
                    requests.add(from.toLocalDate());
                    return List.of();
                }
            };

    private final CandleCursor cursor =
            new CandleCursor() {
                LocalDate last;

                public Optional<LocalDate> last(Company c) {
                    return Optional.ofNullable(last);
                }

                public void acknowledge(Company c, LocalDate day) {
                    last = day;
                }
            };

    private CandleService service(CandlePublisher publisher) {
        return new CandleService(
                Clock.fixed(NOW, ZoneOffset.UTC),
                exchange,
                publisher,
                new SimpleMeterRegistry(),
                cursor);
    }

    @Test
    void doesNotAdvanceDailyCursorUntilAck() {
        var batches = new ArrayList<CandleBatch>();
        var service =
                service(
                        batch -> {
                            batches.add(batch);
                            if (batches.size() == 1)
                                throw new IllegalStateException("broker unavailable");
                        });
        assertThrows(IllegalStateException.class, () -> service.daily(Company.SBER));
        service.daily(Company.SBER);
        service(batches::add).daily(Company.SBER);
        assertEquals(List.of(Company.START, Company.START, LAST), requests);
        assertEquals(CandleBatch.Interval.DAY, batches.getLast().interval());
    }

    @Test
    void expiresStaleRequestsAndCorrelatesEmptyMinuteWindows() {
        var batches = new ArrayList<CandleBatch>();
        var service = service(batches::add);
        var id = UUID.randomUUID();
        service.window(new WindowRequest(id, Company.T, NOW.minusSeconds(7200), NOW));
        assertTrue(requests.isEmpty());
        service.window(
                new WindowRequest(id, Company.T, NOW.minusSeconds(7200), NOW.plusSeconds(60)));
        assertEquals(id, batches.getFirst().articleId());
        assertEquals(CandleBatch.Interval.MINUTE, batches.getFirst().interval());
    }
}
