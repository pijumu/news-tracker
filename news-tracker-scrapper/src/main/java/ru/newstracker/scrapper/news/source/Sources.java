package ru.newstracker.scrapper.news.source;

import java.net.URI;
import java.net.http.HttpClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.newstracker.scrapper.news.application.Feed;

@Configuration
class Sources {
    @Bean
    Feed centralBank(HttpClient http) {
        return new RssFeed("Банк России", URI.create("https://www.cbr.ru/rss/RssPress"), http);
    }

    @Bean
    Feed finam(HttpClient http) {
        return new RssFeed(
                "Финам", URI.create("https://www.finam.ru/analysis/conews/rsspoint/"), http);
    }

    @Bean
    Feed interfax(HttpClient http) {
        return new RssFeed("Интерфакс", URI.create("https://www.interfax.ru/rss.asp"), http);
    }

    @Bean
    Feed kommersant(HttpClient http) {
        return new RssFeed(
                "Коммерсантъ", URI.create("https://www.kommersant.ru/RSS/news.xml"), http);
    }

    @Bean
    @ConditionalOnProperty(name = "tracker.rbc", havingValue = "true")
    Feed rbc(HttpClient http) {
        return new RssFeed(
                "РБК", URI.create("https://rssexport.rbc.ru/rbcnews/news/30/full.rss"), http);
    }
}
