package ru.newstracker.analyzer.intelligence.gateway;

import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.newstracker.analyzer.intelligence.application.LanguageModel;
import tools.jackson.databind.*;

@Component
class ChatClient implements LanguageModel {
    private final HttpClient http =
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build();
    private final ObjectMapper json;
    private final URI endpoint;
    private final String model;
    private final String token;
    private final ChatProtocol protocol;

    ChatClient(
            ObjectMapper json,
            @Value("${llm.url:http://llm-endpoint:8080/v1/chat/completions}") URI endpoint,
            @Value("${llm.model:qwen2.5-1.5b}") String model,
            @Value("${llm.api-key:}") String token,
            @Value("${llm.protocol:openai}") String protocol) {
        this.json = json;
        this.endpoint = endpoint;
        this.model = model;
        this.token = token;
        this.protocol = ChatProtocol.valueOf(protocol.toUpperCase(Locale.ROOT));
    }

    public String name() {
        return model;
    }

    public JsonNode complete(String instruction, String data, Map<String, Object> schema) {
        var payload = json.writeValueAsBytes(protocol.request(model, instruction, data, schema));
        var request =
                HttpRequest.newBuilder(endpoint)
                        .timeout(Duration.ofSeconds(95))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofByteArray(payload));
        if (!token.isBlank()) request.header("Authorization", "Bearer " + token);
        try {
            var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200)
                throw new IllegalStateException("Model HTTP " + response.statusCode());
            var answer = json.readTree(protocol.content(json.readTree(response.body())));
            if (!answer.isObject()) throw new IllegalArgumentException("Invalid model result");
            return answer;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Model interrupted", interrupted);
        } catch (IOException error) {
            throw new IllegalStateException("Model unavailable", error);
        }
    }
}
