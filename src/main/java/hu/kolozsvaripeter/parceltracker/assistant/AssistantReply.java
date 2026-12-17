package hu.kolozsvaripeter.parceltracker.assistant;

import java.util.List;

public record AssistantReply(String answer, Source source, List<Link> links, String notice) {
    public AssistantReply { links = List.copyOf(links); }
    public AssistantReply(String answer, Source source, List<Link> links) { this(answer, source, links, ""); }
    public AssistantReply withNotice(String notice) { return new AssistantReply(answer, source, links, notice); }
    public enum Source { AI, FAQ }
    public record Link(String label, String path) {}
    public enum Language { HU, EN }
}
