package hu.kolozsvaripeter.parceltracker.assistant;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.assistant")
public record AssistantProperties(boolean enabled, String apiKey, @Min(1) @Max(100) int dailyLimit) {
    public boolean configured() { return enabled && apiKey != null && !apiKey.isBlank(); }
    @Override public String toString() { return "AssistantProperties[enabled=" + enabled + ", apiKey=<redacted>, dailyLimit=" + dailyLimit + "]"; }
}
