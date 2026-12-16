package ru.newstracker.scrapper.news.domain;

import java.time.Instant;

public record FeedProgress(String source, Instant through, Instant oldest, Instant gapSince) {}
