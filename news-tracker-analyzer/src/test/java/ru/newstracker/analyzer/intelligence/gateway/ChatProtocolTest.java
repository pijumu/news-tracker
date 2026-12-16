package ru.newstracker.analyzer.intelligence.gateway;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class ChatProtocolTest {
    @Test
    void mapsTheSameSchemaToBothProviderFormats() {
        var schema = Map.<String, Object>of("type", "object");
        var openai = ChatProtocol.OPENAI.request("local", "instruction", "data", schema);
        var ollama = ChatProtocol.OLLAMA.request("local", "instruction", "data", schema);
        assertTrue(openai.containsKey("response_format"));
        assertEquals(schema, ollama.get("format"));
        assertEquals(openai.get("messages"), ollama.get("messages"));
        var result =
                new ObjectMapper()
                        .readTree(
                                """
          {"message":{"content":"native"},"choices":[{"message":{"content":"compatible"}}]}
          """);
        assertEquals("native", ChatProtocol.OLLAMA.content(result));
        assertEquals("compatible", ChatProtocol.OPENAI.content(result));
    }
}
