package hu.kolozsvaripeter.parceltracker.assistant;

import java.util.List;

public record AssistantReply(String answer, Source source, List<Link> links) {
    public AssistantReply { links = List.copyOf(links); }
    public enum Source { AI, FAQ }
    public record Link(String label, String path) {}
    public enum Language { HU, EN }
}
