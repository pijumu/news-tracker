package ru.newstracker.scrapper.news.application;

import java.util.List;
import ru.newstracker.scrapper.news.domain.Article;

public interface Feed {
    String name();

    List<Article> fetch();
}
