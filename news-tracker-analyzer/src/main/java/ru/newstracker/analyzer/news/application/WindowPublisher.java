package ru.newstracker.analyzer.news.application;

import ru.newstracker.analyzer.news.domain.WindowRequest;

public interface WindowPublisher {
    void publish(WindowRequest request);
}
