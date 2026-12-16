package ru.newstracker.scrapper.candles.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record WindowRequest(
        UUID articleId, Company ticker, Instant publishedAt, Instant expiresAt) {
    public WindowRequest {
        Objects.requireNonNull(articleId);
        Objects.requireNonNull(ticker);
        Objects.requireNonNull(publishedAt);
    }
}
