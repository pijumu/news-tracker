package ru.newstracker.scrapper.news.domain;

import java.time.Instant;

public record MissingRange(String source, Instant since, Instant through) {}
