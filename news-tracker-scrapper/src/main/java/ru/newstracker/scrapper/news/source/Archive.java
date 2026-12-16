package ru.newstracker.scrapper.news.source;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import ru.newstracker.scrapper.news.application.Feed;
import ru.newstracker.scrapper.news.domain.Article;

@Component
@ConditionalOnProperty(name = "tracker.archive", matchIfMissing = true)
class Archive implements Feed {
    private final List<Article> items;

    Archive() throws IOException {
        var file = new ClassPathResource("archive.tsv");
        try (var reader =
                new BufferedReader(
                        new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            items =
                    reader.lines()
                            .map(line -> line.split("\t", 3))
                            .map(
                                    row ->
                                            new Article(
                                                    name(),
                                                    row[2],
                                                    URI.create(row[1]),
                                                    OffsetDateTime.parse(row[0]).toInstant()))
                            .toList();
        }
    }

    public String name() {
        return "Интерфакс · архив";
    }

    public List<Article> fetch() {
        return items;
    }
}
