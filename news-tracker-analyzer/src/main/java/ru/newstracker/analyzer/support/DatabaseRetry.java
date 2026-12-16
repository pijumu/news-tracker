package ru.newstracker.analyzer.support;

import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

@Component
public class DatabaseRetry {
    private final RetryTemplate retry =
            new RetryTemplate(
                    RetryPolicy.builder()
                            .includes(DataAccessException.class)
                            .maxRetries(5)
                            .delay(Duration.ofSeconds(1))
                            .build());

    public <T> T call(Supplier<T> request) {
        return retry.invoke(request);
    }

    public void run(Runnable command) {
        retry.invoke(command);
    }
}
