package ru.newstracker.scrapper.news.source;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;

final class FeedDownload {
    private static final RetryTemplate RETRY =
            new RetryTemplate(
                    RetryPolicy.builder()
                            .includes(IOException.class)
                            .maxRetries(2)
                            .delay(Duration.ofMillis(500))
                            .build());

    private FeedDownload() {}

    static byte[] get(HttpClient http, HttpRequest request) {
        try {
            return RETRY.execute(() -> download(http, request));
        } catch (RetryException e) {
            throw new IllegalStateException("Cannot fetch " + request.uri(), e);
        }
    }

    private static byte[] download(HttpClient http, HttpRequest request)
            throws IOException, InterruptedException {
        var pending = http.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray());
        try {
            var response = pending.get(15, TimeUnit.SECONDS);
            if (response.statusCode() != 200)
                throw new IOException("RSS HTTP " + response.statusCode());
            return response.body();
        } catch (ExecutionException | TimeoutException e) {
            throw new IOException("RSS download failed", e);
        } finally {
            if (!pending.isDone()) pending.cancel(true);
        }
    }
}
