package ru.newstracker.analyzer.news.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record Item(
        UUID id,
        String title,
        String source,
        String url,
        Instant publishedAt,
        String status,
        String category,
        BigDecimal change,
        Instant peakAt,
        boolean saved,
        java.util.Map<String, Integer> scores,
        String tone,
        String model,
        String origin) {}
