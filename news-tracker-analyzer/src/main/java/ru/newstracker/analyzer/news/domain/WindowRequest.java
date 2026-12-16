package ru.newstracker.analyzer.news.domain;

import java.time.Instant;
import java.util.UUID;
import ru.newstracker.analyzer.market.domain.Company;

public record WindowRequest(
        UUID articleId, Company ticker, Instant publishedAt, Instant expiresAt) {}
