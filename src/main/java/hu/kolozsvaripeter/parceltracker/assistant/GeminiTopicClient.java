package hu.kolozsvaripeter.parceltracker.assistant;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

/** Receives only canonical topic IDs. No raw question, user identity or application data leaves the server. */
@Component
public class GeminiTopicClient {
    static final URI ENDPOINT = URI.create("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent");
    private final AssistantProperties properties;
    private final JsonMapper json;
    private final HttpClient http;

    public GeminiTopicClient(AssistantProperties properties, JsonMapper json, @Qualifier("assistantHttpClient") HttpClient http) {
        this.properties = properties; this.json = json; this.http = http;
    }
    public boolean configured() { return properties.configured(); }

    public HelpTopic select(List<HelpTopic> hints) throws IOException, InterruptedException {
        var ids = hints.stream().map(Enum::name).toList();
        var schema = Map.of("type", "object", "properties", Map.of("topic", Map.of("type", "string", "enum", ids)), "required", List.of("topic"), "additionalProperties", false);
        var requestBody = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", "Select the most relevant ParcelTracker help topic from the provided ranked topic hints. Return only the topic JSON. Do not generate an answer or URLs."))),
                "contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", "Ranked help topic hints: " + String.join(", ", ids))))),
                "generationConfig", Map.of("maxOutputTokens", 512, "responseMimeType", "application/json", "responseJsonSchema", schema));
        var request = HttpRequest.newBuilder(ENDPOINT).timeout(Duration.ofSeconds(8))
                .header("Content-Type", "application/json").header("x-goog-api-key", properties.apiKey().strip())
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(requestBody))).build();
        var response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200 || response.body() == null || response.body().length() > 16384) throw new IOException("AI provider unavailable");
        var candidate = json.readTree(response.body()).path("candidates").path(0);
        if (!"STOP".equals(candidate.path("finishReason").asText())) throw new IOException("Incomplete AI response");
        StringBuilder text = new StringBuilder();
        for (var part : candidate.path("content").path("parts")) if (!part.path("thought").asBoolean(false)) text.append(part.path("text").asText(""));
        var selected = json.readTree(text.toString());
        if (!selected.isObject() || selected.size() != 1) throw new IOException("Invalid AI response");
        return hints.stream().filter(t -> t.name().equals(selected.path("topic").asText())).findFirst()
                .orElseThrow(() -> new IOException("Unknown AI topic"));
    }
}
