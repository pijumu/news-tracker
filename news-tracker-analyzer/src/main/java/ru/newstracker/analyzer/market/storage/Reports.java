package ru.newstracker.analyzer.market.storage;

import java.io.IOException;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.market.domain.Company;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class Reports {
    private final JsonNode catalog;

    public Reports(ObjectMapper json) throws IOException {
        catalog = json.readTree(new ClassPathResource("reports.json").getContentAsByteArray());
    }

    public JsonNode find(Company ticker) {
        return catalog.get(ticker.name());
    }
}
