package hu.kolozsvaripeter.parceltracker.assistant;

import org.springframework.stereotype.Service;
import java.util.List;
import static hu.kolozsvaripeter.parceltracker.assistant.AssistantReply.*;

@Service
public class AssistantService {
    private final GeminiHelpClient client;
    private final AssistantBudget budget;
    public AssistantService(GeminiHelpClient client, AssistantBudget budget) { this.client = client; this.budget = budget; }

    public AssistantReply ask(String question, Language language, String sessionId) {
        return ask(question, language, sessionId, List.of());
    }
    public AssistantReply ask(String question, Language language, String sessionId, List<AssistantTurn> history) {
        // Keyword matching is only the offline fallback. It must never gate real AI requests.
        var hints = HelpTopic.hints(question);
        var greeting = HelpTopic.greeting(question, language);
        var fallback = greeting != null ? greeting : (hints.isEmpty() ? HelpTopic.GENERAL : hints.getFirst()).reply(language, Source.FAQ);
        if (!client.configured()) return fallback.withNotice(language == Language.EN
            ? "Gemini is not configured. Basic help is answering; this is not an AI response."
            : "A Gemini még nincs beállítva. Most az alap súgó válaszol, nem az AI.");
        if (!budget.acquire(sessionId)) return fallback.withNotice(language == Language.EN
            ? "AI is temporarily unavailable or its request limit was reached. Basic help is answering."
            : "Az AI átmenetileg nem elérhető, vagy elfogyott a kérdéskerete. Most az alap súgó válaszol.");
        boolean failed = true;
        try {
            var answer = client.answer(question, language, history);
            failed = false;
            return answer;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            // Never log conversation text, API keys or upstream response details.
        } finally { budget.release(failed); }
        return fallback.withNotice(language == Language.EN
            ? "Gemini could not answer right now. Basic help is answering."
            : "A Gemini most nem tudott válaszolni. Az alap súgó válaszát mutatom.");
    }
}
