package ru.newstracker.analyzer.intelligence.application;

import java.util.*;
import tools.jackson.databind.JsonNode;

public final class StructuredAnswer {
    private static final List<String> TONES = List.of("positive", "negative", "neutral", "mixed");

    private StructuredAnswer() {}

    public static Map<String, Object> schema(Map<String, Object> fields) {
        var properties = new LinkedHashMap<>(fields);
        properties.put("tone", Map.of("type", "string", "enum", TONES));
        return Map.of(
                "type",
                "object",
                "properties",
                properties,
                "required",
                List.copyOf(properties.keySet()),
                "additionalProperties",
                false);
    }

    public static String tone(JsonNode result) {
        var tone = result.path("tone").asString("");
        if (!TONES.contains(tone)) throw new IllegalArgumentException("Invalid tone");
        return tone;
    }
}
