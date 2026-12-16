package ru.newstracker.analyzer.intelligence.gateway;

import java.util.*;
import tools.jackson.databind.JsonNode;

enum ChatProtocol {
    OPENAI {
        void format(Map<String, Object> body, Map<String, Object> schema) {
            body.put("temperature", 0);
            body.put("max_tokens", 250);
            body.put(
                    "response_format",
                    Map.of(
                            "type",
                            "json_schema",
                            "json_schema",
                            Map.of("name", "analysis", "strict", true, "schema", schema)));
        }

        String content(JsonNode response) {
            return response.path("choices").path(0).path("message").path("content").asString("");
        }
    },
    OLLAMA {
        void format(Map<String, Object> body, Map<String, Object> schema) {
            body.put("format", schema);
            body.put("options", Map.of("temperature", 0, "num_predict", 250));
        }

        String content(JsonNode response) {
            return response.path("message").path("content").asString("");
        }
    };

    abstract void format(Map<String, Object> body, Map<String, Object> schema);

    abstract String content(JsonNode response);

    Map<String, Object> request(
            String model, String system, String data, Map<String, Object> schema) {
        var body = new LinkedHashMap<String, Object>();
        body.put("model", model);
        body.put("stream", false);
        body.put(
                "messages",
                List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", data)));
        format(body, schema);
        return body;
    }
}
