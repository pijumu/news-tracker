package ru.newstracker.scrapper.news.application;

import java.util.Optional;
import ru.newstracker.scrapper.news.domain.MissingRange;

public interface GapTracker {
    Optional<MissingRange> due(String source);

    void resolve(MissingRange range);
}
