package hu.kolozsvaripeter.parceltracker.assistant;

import org.springframework.stereotype.Service;
import static hu.kolozsvaripeter.parceltracker.assistant.AssistantReply.*;

@Service
public class AssistantService {
    private final GeminiTopicClient client;
    private final AssistantBudget budget;
    public AssistantService(GeminiTopicClient client, AssistantBudget budget) { this.client = client; this.budget = budget; }

    public AssistantReply ask(String question, Language language, String sessionId) {
        var hints = HelpTopic.hints(question);
        HelpTopic fallback = hints.isEmpty() ? HelpTopic.GENERAL : hints.getFirst();
        if (hints.isEmpty() || !client.configured() || !budget.acquire(sessionId)) return fallback.reply(language, Source.FAQ);
        boolean failed = true;
        try {
            HelpTopic topic = client.select(hints);
            failed = false;
            return topic.reply(language, Source.AI);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return fallback.reply(language, Source.FAQ);
        } catch (Exception exception) {
            // Deliberately do not log the question, API key, upstream response or exception details.
            return fallback.reply(language, Source.FAQ);
        } finally { budget.release(failed); }
    }
}
