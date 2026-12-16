package ru.newstracker.scrapper.reports.source.disclosure;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.*;
import org.springframework.core.retry.*;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.reports.application.FilingSource;
import ru.newstracker.scrapper.reports.domain.*;
import ru.newstracker.scrapper.reports.domain.Filing.*;

@Component
class DisclosureSource implements FilingSource {
    private final Clock clock;
    private final HttpClient http =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(6))
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .build();
    private final RetryTemplate retry =
            new RetryTemplate(
                    RetryPolicy.builder()
                            .includes(IOException.class)
                            .maxRetries(2)
                            .delay(Duration.ofSeconds(2))
                            .build());

    DisclosureSource(Clock clock) {
        this.clock = clock;
    }

    public Optional<Filing> latest(Issuer issuer, Period period) {
        var index =
                "https://smart-lab.ru/q/"
                        + issuer
                        + "/f/"
                        + (period == Period.FY ? "y" : "q")
                        + "/MSFO/";
        var today = LocalDate.now(clock.withZone(ZoneId.of("Europe/Moscow")));
        return ReportIndex.latest(
                issuer,
                period,
                today,
                new String(fetch(index, 1024 * 1024), StandardCharsets.UTF_8));
    }

    public ReportEvent extract(Filing filing) {
        var document = fetch(filing.url().toString(), 24 * 1024 * 1024);
        return StatementReader.read(filing, ReportArchive.pdf(document));
    }

    private byte[] fetch(String url, int limit) {
        try {
            var request =
                    HttpRequest.newBuilder(URI.create(url))
                            .timeout(Duration.ofSeconds(60))
                            .GET()
                            .build();
            return retry.execute(() -> download(request, limit));
        } catch (RetryException e) {
            throw new IllegalStateException(
                    "Report download failed for " + url + ": " + e.getCause().getMessage(), e);
        }
    }

    private byte[] download(HttpRequest request, int limit) throws IOException {
        var response =
                http.sendAsync(
                        request,
                        HttpResponse.BodyHandlers.limiting(
                                HttpResponse.BodyHandlers.ofByteArray(), limit));
        try {
            var result = response.get(65, TimeUnit.SECONDS);
            int status = result.statusCode();
            if (status >= 500 || status == 408)
                throw new IOException("Report server HTTP " + status);
            if (status != 200) throw new IllegalStateException("Report HTTP " + status);
            return result.body();
        } catch (InterruptedException e) {
            response.cancel(true);
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted report download", e);
        } catch (TimeoutException e) {
            response.cancel(true);
            throw new IOException("Report download timed out", e);
        } catch (ExecutionException e) {
            throw new IOException(e.getCause());
        }
    }
}
