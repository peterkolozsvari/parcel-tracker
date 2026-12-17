package hu.kolozsvaripeter.parceltracker.assistant;

import jakarta.validation.constraints.*;

public record AssistantTurn(@NotNull Role role, @NotBlank @Size(max = 1600) String text) {
    public enum Role { USER, ASSISTANT }
}
