package ru.newstracker.scrapper.candles.moex;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import ru.newstracker.scrapper.candles.domain.Company;
import tools.jackson.databind.json.JsonMapper;

class MoexClientTest {
    private final JsonMapper json = new JsonMapper();

    @Test
    void followsRequestedColumnOrder() {
        var body =
                """
            {"candles":{"data":[[42,43,44,41,98765,"2023-10-19 10:11:00"]]}}
            """;
        var price = MoexClient.parse(json, body.getBytes(StandardCharsets.UTF_8), "T").getFirst();
        assertEquals(42, price.open().intValueExact());
        assertEquals(44, price.high().intValueExact());
        assertEquals(41, price.low().intValueExact());
        assertEquals(43, price.close().intValueExact());
        assertEquals(98765, price.volume());
        assertEquals(11, price.start().getMinute());
    }

    @Test
    void distinguishesNoTradesFromApiError() {
        assertTrue(MoexClient.parse(json, "{\"candles\":{\"data\":[]}}".getBytes(), "T").isEmpty());
        assertThrows(
                IllegalArgumentException.class, () -> MoexClient.parse(json, "{}".getBytes(), "T"));
    }

    @Test
    void splitsTickerHistoryWithoutOverlaps() {
        var change = LocalDate.of(2024, 7, 24);
        var periods = Company.YDEX.periods(Company.START, change);
        assertEquals("YNDX", periods.getFirst().symbol());
        assertEquals(change.minusDays(1), periods.getFirst().until());
        assertEquals("YDEX", periods.getLast().symbol());
        assertEquals(change, periods.getLast().from());
        assertEquals(1, Company.YDEX.periods(change, change.plusDays(10)).size());
    }

    @Test
    void onlyRebasesOldReceipts() {
        var old = new BigDecimal("701.35");
        assertEquals(0, new BigDecimal("100").compareTo(Company.adjusted("AGRO", old)));
        for (var symbol : new String[] {"RAGR", "T", "PLZL"})
            assertEquals(0, old.compareTo(Company.adjusted(symbol, old)));
    }
}
