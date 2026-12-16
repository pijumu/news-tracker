package ru.newstracker.scrapper.candles.moex;

import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyStore;
import java.security.cert.CertificateFactory;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManagerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.candles.application.Exchange;
import ru.newstracker.scrapper.candles.domain.*;
import tools.jackson.databind.ObjectMapper;

@Component
public class MoexClient implements Exchange {
    private static final String CANDLES =
            "https://iss.moex.com/iss/engines/stock/markets/shares/boards/TQBR/securities/%s/candles.json"
                    + "?iss.meta=off&candles.columns=open,close,high,low,volume,begin&interval=%d&from=%s&till=%s&start=%d";
    private final HttpClient http;
    private final ObjectMapper json;
    private final MeterRegistry metrics;
    private final RetryTemplate retry =
            new RetryTemplate(
                    RetryPolicy.builder()
                            .includes(IOException.class)
                            .maxRetries(2)
                            .delay(Duration.ofMillis(600))
                            .build());

    public MoexClient(ObjectMapper json, MeterRegistry metrics) throws Exception {
        this.json = json;
        this.metrics = metrics;
        http =
                HttpClient.newBuilder()
                        .sslContext(exchangeTls())
                        .connectTimeout(Duration.ofSeconds(4))
                        .build();
    }

    private static SSLContext exchangeTls() throws Exception {
        // Scope this additional trust root to the fixed ISS host only.
        var store = KeyStore.getInstance(KeyStore.getDefaultType());
        store.load(null, null);
        try (var stream = new ClassPathResource("moex-root.crt").getInputStream()) {
            store.setCertificateEntry(
                    "moex", CertificateFactory.getInstance("X.509").generateCertificate(stream));
        }
        var factory = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        factory.init(store);
        var context = SSLContext.getInstance("TLS");
        context.init(null, factory.getTrustManagers(), null);
        return context;
    }

    public List<Candle> daily(Company company, LocalDate from, LocalDate until) {
        return range(company, from, until, 24);
    }

    public List<Candle> intraday(Company company, LocalDate from, LocalDate until) {
        return range(company, from, until, 10);
    }

    private List<Candle> range(Company company, LocalDate from, LocalDate until, int interval) {
        List<Candle> result = new ArrayList<>();
        for (var period : company.periods(from, until)) {
            int offset = 0;
            while (true) {
                var page =
                        fetch(
                                period.symbol(),
                                interval,
                                period.from().toString(),
                                period.until(),
                                offset);
                result.addAll(page);
                if (page.size() < 500) break;
                offset += page.size();
            }
        }
        return result;
    }

    public List<Candle> minutes(Company company, LocalDateTime publication, LocalDate until) {
        var start = publication.minusMinutes(60).withSecond(0).withNano(0);
        return fetch(
                company.symbolAt(publication.toLocalDate()),
                1,
                start.toString().replace("T", "%20") + ":00",
                until,
                0);
    }

    private List<Candle> fetch(
            String symbol, int interval, String from, LocalDate until, int offset) {
        var uri = URI.create(CANDLES.formatted(symbol, interval, from, until, offset));
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(12)).build();
        return metrics.timer(
                        "scrapper.moex",
                        "interval",
                        interval == 1 ? "minute" : interval == 10 ? "intraday" : "daily")
                .record(() -> parse(json, download(request), symbol));
    }

    private byte[] download(HttpRequest request) {
        try {
            return retry.execute(
                    () -> {
                        var response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
                        if (response.statusCode() != 200)
                            throw new IOException("ISS HTTP " + response.statusCode());
                        return response.body();
                    });
        } catch (RetryException e) {
            throw new IllegalStateException("Cannot load " + request.uri(), e);
        }
    }

    static List<Candle> parse(ObjectMapper json, byte[] body, String symbol) {
        var data = json.readTree(body).path("candles").path("data");
        if (!data.isArray()) throw new IllegalArgumentException("Invalid ISS candles");
        var candles = new ArrayList<Candle>();
        for (var row : data) {
            var start = LocalDateTime.parse(row.get(5).asString().replace(' ', 'T'));
            candles.add(
                    new Candle(
                            start,
                            Company.adjusted(symbol, row.get(0).decimalValue()),
                            Company.adjusted(symbol, row.get(2).decimalValue()),
                            Company.adjusted(symbol, row.get(3).decimalValue()),
                            Company.adjusted(symbol, row.get(1).decimalValue()),
                            row.get(4).asLong()));
        }
        return candles;
    }
}
