package hu.kolozsvaripeter.parceltracker.assistant;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.List;
import static hu.kolozsvaripeter.parceltracker.assistant.AssistantReply.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssistantServiceTest {
    final GeminiHelpClient client = mock(GeminiHelpClient.class);
    final AssistantBudget budget = mock(AssistantBudget.class);
    final AssistantService service = new AssistantService(client, budget);

    @Test void noKeyStillProvidesHelpButExplainsThatItIsNotAi() throws Exception {
        var reply = service.ask("Hol módosíthatom a címemet?", Language.HU, "session");
        assertEquals(Source.FAQ, reply.source());
        assertEquals("/my-profile", reply.links().getFirst().path());
        assertTrue(reply.notice().contains("nincs beállítva"));
        verify(client, never()).answer(anyString(), any(), anyList());
        verifyNoInteractions(budget);
    }
    @Test void greetingAndThanksWorkEvenWithoutAKey() {
        var greeting = service.ask("Szia!", Language.HU, "session");
        assertTrue(greeting.answer().startsWith("Szia!"));
        assertTrue(greeting.links().isEmpty());
        assertEquals(Source.FAQ,greeting.source());
        assertTrue(service.ask("Thanks!", Language.EN,"session").answer().contains("welcome"));
        assertTrue(service.ask("Hello", Language.EN,"session").answer().startsWith("Hi!"));
    }
    @Test void configuredAiReceivesFullQuestionEvenWhenItContainsNoKnownKeyword() throws Exception {
        when(client.configured()).thenReturn(true);
        when(budget.acquire("session")).thenReturn(true);
        var generated = new AssistantReply("Szia! Miben segíthetek?", Source.AI, List.of());
        when(client.answer("Szia!", Language.HU, List.of())).thenReturn(generated);
        assertSame(generated,service.ask("Szia!",Language.HU,"session"));
        verify(client).answer("Szia!",Language.HU,List.of());
        verify(budget).release(false);
    }
    @Test void followUpQuestionPassesBoundedConversationToTheProvider() throws Exception {
        when(client.configured()).thenReturn(true); when(budget.acquire("session")).thenReturn(true);
        var history=List.of(new AssistantTurn(AssistantTurn.Role.USER,"Where can I change my address?"),
            new AssistantTurn(AssistantTurn.Role.ASSISTANT,"Open My profile."));
        var generated=new AssistantReply("You can open your saved address on My profile.",Source.AI,List.of(new Link("My profile","/my-profile")));
        when(client.answer("Where is that?",Language.EN,history)).thenReturn(generated);
        assertSame(generated,service.ask("Where is that?",Language.EN,"session",history));
        verify(client).answer("Where is that?",Language.EN,history);
    }
    @Test void quotaExhaustionUsesFaqWithoutCallingProvider() throws Exception {
        when(client.configured()).thenReturn(true);
        var reply = service.ask("Hogyan adhatok fel csomagot?", Language.HU, "session");
        assertEquals(Source.FAQ, reply.source()); assertFalse(reply.notice().isBlank());
        verify(client, never()).answer(anyString(),any(),anyList());
    }
    @Test void providerFailureFallsBackWithoutDisclosingInternalError() throws Exception {
        when(client.configured()).thenReturn(true); when(budget.acquire(any())).thenReturn(true);
        when(client.answer(anyString(),any(),anyList())).thenThrow(new IOException("secret provider response"));
        var reply=service.ask("Hol vannak a küldeményeim?",Language.HU,"session");
        assertEquals(Source.FAQ,reply.source()); assertFalse(reply.answer().contains("secret"));
        assertTrue(reply.notice().contains("nem tudott válaszolni")); verify(budget).release(true);
    }
    @Test void interruptionPreservesThreadFlagAndReleasesBudget() throws Exception {
        when(client.configured()).thenReturn(true); when(budget.acquire(any())).thenReturn(true);
        when(client.answer(anyString(),any(),anyList())).thenThrow(new InterruptedException());
        try {
            assertEquals(Source.FAQ,service.ask("login",Language.EN,"session").source());
            assertTrue(Thread.currentThread().isInterrupted()); verify(budget).release(true);
        } finally {Thread.interrupted();}
    }
    @Test void logsSafeCategoryAndStatusWithoutExceptionMessagesOrConversation() throws Exception {
        var logger = (ch.qos.logback.classic.Logger) org.slf4j.LoggerFactory.getLogger(AssistantService.class);
        var appender = new ch.qos.logback.core.read.ListAppender<ch.qos.logback.classic.spi.ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        when(client.configured()).thenReturn(true);
        when(budget.acquire(any())).thenReturn(true);
        try {
            when(client.answer(anyString(), any(), anyList())).thenThrow(
                new AssistantProviderException(AssistantProviderException.Failure.HTTP_ERROR, 403),
                new HttpTimeoutException("secret timeout data"),
                new IOException("secret network data"),
                new IllegalStateException("secret internal data"));
            for (int i = 0; i < 4; i++) {
                var reply = service.ask("private conversation", Language.HU, "session");
                assertEquals(Source.FAQ, reply.source());
                assertFalse(reply.notice().contains("secret"));
            }
            assertEquals(List.of("Gemini request failed: category=HTTP_ERROR, httpStatus=403",
                "Gemini request failed: category=TIMEOUT", "Gemini request failed: category=NETWORK",
                "Gemini request failed: category=INTERNAL"),
                appender.list.stream().map(ch.qos.logback.classic.spi.ILoggingEvent::getFormattedMessage).toList());
            assertTrue(appender.list.stream().allMatch(event -> event.getThrowableProxy() == null));
            verify(budget, times(4)).release(true);
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }
    @Test void fallbackLinksRemainAllowlisted() {
        var paths=List.of("/registration","/login","/my-profile","/shipments/new","/my-shipments","/contact","/faq");
        for(var topic:HelpTopic.values())for(var language:Language.values())for(var link:topic.reply(language,Source.FAQ).links())assertTrue(paths.contains(link.path()));
    }
}
