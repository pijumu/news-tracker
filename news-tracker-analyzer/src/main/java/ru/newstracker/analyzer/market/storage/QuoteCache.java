package ru.newstracker.analyzer.market.storage;

import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class QuoteCache {
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final MeterRegistry metrics;

    QuoteCache(StringRedisTemplate redis, ObjectMapper json, MeterRegistry metrics) {
        this.redis = redis;
        this.json = json;
        this.metrics = metrics;
    }

    public String get(String key, Supplier<?> load) {
        try {
            var value = redis.opsForValue().get(key);
            if (value != null) {
                metrics.counter("analyzer.cache", "result", "hit").increment();
                return value;
            }
        } catch (DataAccessException e) {
            metrics.counter("analyzer.cache", "result", "error").increment();
        }
        metrics.counter("analyzer.cache", "result", "miss").increment();
        var result = json.writeValueAsString(load.get());
        try {
            if (!result.equals("[]")) redis.opsForValue().set(key, result, Duration.ofSeconds(15));
        } catch (DataAccessException e) {
            metrics.counter("analyzer.cache", "result", "error").increment();
        }
        return result;
    }
}
