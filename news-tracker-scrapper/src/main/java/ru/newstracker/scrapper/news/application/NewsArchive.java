package ru.newstracker.scrapper.news.application;

import java.time.Instant;
import java.util.List;
import ru.newstracker.scrapper.news.domain.Article;

public interface NewsArchive {
    boolean supports(String source);

    record Page(List<Article> articles, boolean complete) {}

    Page between(String source, Instant from, Instant through);
}
