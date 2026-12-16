package ru.newstracker.analyzer.market.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PricePoint(LocalDateTime start, BigDecimal close) {}
