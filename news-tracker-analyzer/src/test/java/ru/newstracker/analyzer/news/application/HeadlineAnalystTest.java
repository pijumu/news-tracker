package ru.newstracker.analyzer.news.application;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.Test;
import ru.newstracker.analyzer.intelligence.application.LanguageModel;
import ru.newstracker.analyzer.market.domain.Company;
import ru.newstracker.analyzer.news.domain.Story;
import tools.jackson.databind.*;

class HeadlineAnalystTest {
    private final Story story =
            new Story(
                    "ЦБ",
                    "Изменилась ключевая ставка",
                    URI.create("https://www.cbr.ru/"),
                    Instant.EPOCH,
                    Set.of(),
                    1);

    private HeadlineAnalyst analyst(Map<String, Object> scores) {
        return new HeadlineAnalyst(
                new LanguageModel() {
                    public String name() {
                        return "test-model";
                    }

                    public JsonNode complete(
                            String instruction, String data, Map<String, Object> schema) {
                        assertTrue(data.contains("Макроэкономика"));
                        assertEquals(8, ((List<?>) schema.get("required")).size());
                        return new ObjectMapper().valueToTree(scores);
                    }
                });
    }

    @Test
    void indirectLinksUseInclusiveThresholdAndDeterministicIds() {
        var inputs =
                Map.<String, Object>of(
                        "SBER", 75, "YDEX", 0, "T", 74, "RAGR", 22, "PLZL", 0, "GAZP", 15, "MTSS",
                        65, "tone", "mixed");
        var result = analyst(inputs).analyze(story);
        assertEquals(List.of(Company.SBER), result.related(75));
        assertEquals(7, result.scores().size());
        assertEquals("mixed", result.tone());
        assertEquals(story.assign(Company.SBER).id(), story.assign(Company.SBER).id());
        assertNotEquals(story.assign(Company.SBER).id(), story.assign(Company.T).id());
    }

    @Test
    void partialOutOfRangeAndInvalidToneAreRejected() {
        var scores = new HashMap<String, Object>();
        scores.put("tone", "negative");
        assertThrows(IllegalArgumentException.class, () -> analyst(scores).analyze(story));
        for (var ticker : Company.values()) scores.put(ticker.name(), 40);
        for (var invalid : List.of(101, -1, "80", 10.5, Long.MAX_VALUE)) {
            scores.put("T", invalid);
            assertThrows(IllegalArgumentException.class, () -> analyst(scores).analyze(story));
        }
        scores.put("T", 80);
        scores.put("tone", "buy");
        assertThrows(IllegalArgumentException.class, () -> analyst(scores).analyze(story));
    }
}
