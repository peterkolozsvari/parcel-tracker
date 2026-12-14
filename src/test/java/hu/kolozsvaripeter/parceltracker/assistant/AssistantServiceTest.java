package hu.kolozsvaripeter.parceltracker.assistant;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;
import static hu.kolozsvaripeter.parceltracker.assistant.AssistantReply.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssistantServiceTest {
    final GeminiTopicClient client = mock(GeminiTopicClient.class);
    final AssistantBudget budget = mock(AssistantBudget.class);
    final AssistantService service = new AssistantService(client, budget);

    @Test void noKeyStillProvidesUsefulLocalizedHelpAndRealLinks() throws Exception {
        var reply = service.ask("Hol módosíthatom a címemet?", Language.HU, "session");
        assertEquals(Source.FAQ, reply.source());
        assertEquals("/my-profile", reply.links().getFirst().path());
        assertTrue(reply.answer().contains("mentett feladási"));
        verify(client, never()).select(any());
        verifyNoInteractions(budget);
    }
    @Test void noTopicReturnsGeneralHelpWithoutProviderRequest() {
        var reply = service.ask("What is the weather tomorrow?", Language.EN, "session");
        assertEquals(Source.FAQ, reply.source());
        assertEquals("/faq", reply.links().getFirst().path());
        assertTrue(reply.answer().contains("I cannot access personal data"));
        verifyNoInteractions(client, budget);
    }
    @Test void modelOnlySelectsCuratedContentAndReceivesNoRawQuestion() throws Exception {
        when(client.configured()).thenReturn(true);
        when(budget.acquire("session")).thenReturn(true);
        when(client.select(any())).thenReturn(HelpTopic.PROFILE);
        var reply = service.ask("My profile address is Private Street 42; email private@example.test", Language.EN, "session");
        assertEquals(Source.AI, reply.source());
        assertEquals("/my-profile", reply.links().getFirst().path());
        verify(client).select(List.of(HelpTopic.PROFILE));
        verify(budget).release(false);
        assertFalse(reply.answer().contains("Private Street"));
        assertFalse(reply.answer().contains("private@example.test"));
    }
    @Test void quotaExhaustionUsesFaqWithoutCallingProvider() throws Exception {
        when(client.configured()).thenReturn(true);
        var reply = service.ask("Hogyan adhatok fel csomagot?", Language.HU, "session");
        assertEquals(Source.FAQ, reply.source());
        assertEquals("/shipments/new", reply.links().getFirst().path());
        verify(client, never()).select(any());
    }
    @Test void providerFailureFallsBackAndActivatesCooldown() throws Exception {
        when(client.configured()).thenReturn(true);
        when(budget.acquire(any())).thenReturn(true);
        when(client.select(any())).thenThrow(new IOException("secret provider response"));
        var reply = service.ask("Hol vannak a küldeményeim?", Language.HU, "session");
        assertEquals(Source.FAQ, reply.source());
        assertFalse(reply.answer().contains("secret"));
        verify(budget).release(true);
    }
    @Test void interruptionPreservesThreadFlagAndReleasesBudget() throws Exception {
        when(client.configured()).thenReturn(true);
        when(budget.acquire(any())).thenReturn(true);
        when(client.select(any())).thenThrow(new InterruptedException());
        try {
            assertEquals(Source.FAQ, service.ask("login", Language.EN, "session").source());
            assertTrue(Thread.currentThread().isInterrupted());
            verify(budget).release(true);
        } finally { Thread.interrupted(); }
    }
    @Test void everyReturnedLinkComesFromThePublicHelpAllowlist() {
        var paths = List.of("/registration", "/login", "/my-profile", "/shipments/new", "/my-shipments", "/contact", "/faq");
        for (var topic : HelpTopic.values()) for (var language : Language.values()) {
            var reply = topic.reply(language, Source.FAQ);
            assertFalse(reply.answer().isBlank());
            for (var link : reply.links()) assertTrue(paths.contains(link.path()));
        }
        assertEquals(HelpTopic.PROFILE, HelpTopic.hints("Hol módosíthatom a címemet?").getFirst());
        assertEquals(HelpTopic.STATUS, HelpTopic.hints("Mit jelentenek a státuszok?").getFirst());
    }
}
