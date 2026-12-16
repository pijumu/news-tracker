package ru.newstracker.scrapper.news.application;

import ru.newstracker.scrapper.news.domain.ArticleEvent;

public interface ArticlePublisher {
    void publish(ArticleEvent article);
}
