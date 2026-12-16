package ru.newstracker.scrapper.news.source;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.w3c.dom.Element;
import ru.newstracker.scrapper.news.application.Feed;
import ru.newstracker.scrapper.news.domain.Article;

public record RssFeed(String name, URI uri, HttpClient http) implements Feed {
    private static final Logger log = LoggerFactory.getLogger(RssFeed.class.getName());

    @Override
    public List<Article> fetch() {
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(12)).build();
        return parse(FeedDownload.get(http, request));
    }

    List<Article> parse(byte[] bytes) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            var doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(bytes));
            var items = doc.getElementsByTagName("item");
            List<Article> articles = new ArrayList<>();
            for (int i = 0; i < items.getLength(); i++) {
                Element item = (Element) items.item(i);
                try {
                    var date =
                            ZonedDateTime.parse(
                                    field(item, "pubDate"), DateTimeFormatter.RFC_1123_DATE_TIME);
                    String url = field(item, "link").replaceFirst("[?&]utm_source=.*", "");
                    articles.add(
                            new Article(
                                    name, field(item, "title"), URI.create(url), date.toInstant()));
                } catch (RuntimeException e) {
                    log.warn("{} skipped invalid RSS entry {}: {}", name, i, e.getMessage());
                }
            }
            return articles;
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid RSS from " + name, e);
        }
    }

    private static String field(Element item, String tag) {
        var node = item.getElementsByTagName(tag).item(0);
        if (node == null) throw new IllegalArgumentException("Missing " + tag);
        return node.getTextContent().strip();
    }
}
