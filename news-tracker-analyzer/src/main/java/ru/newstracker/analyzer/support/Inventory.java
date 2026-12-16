package ru.newstracker.analyzer.support;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

public final class Inventory<K extends Enum<K>> {
    private final Map<K, AtomicLong> values;

    public Inventory(MeterRegistry registry, String metric, String tag, Class<K> keys) {
        values = new EnumMap<>(keys);
        for (K key : keys.getEnumConstants()) {
            var value = new AtomicLong();
            values.put(key, value);
            Gauge.builder(metric, value, AtomicLong::get).tag(tag, key.name()).register(registry);
        }
    }

    public void refresh(Map<K, Long> counts) {
        values.forEach((key, value) -> value.set(counts.getOrDefault(key, 0L)));
    }
}
