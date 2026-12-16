package ru.newstracker.analyzer.intelligence.application;

import java.util.Map;
import tools.jackson.databind.JsonNode;

public interface LanguageModel {
    String name();

    JsonNode complete(String instruction, String data, Map<String, Object> schema);
}
