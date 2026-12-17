package hu.kolozsvaripeter.parceltracker.assistant;

import org.junit.jupiter.api.Test;
import java.time.*;
import static org.junit.jupiter.api.Assertions.*;

class AssistantBudgetTest {
    final MutableClock clock = new MutableClock();
    final AssistantBudget budget = new AssistantBudget(new AssistantProperties(true, "key", 30), clock);
    @Test void onlyOneConcurrentProviderRequestIsAllowed() {
        assertTrue(budget.acquire("one"));
        assertFalse(budget.acquire("two"));
        budget.release(false);
        assertTrue(budget.acquire("two"));
    }
    @Test void sessionHasFiveDailyAiCalls() {
        for (int i=0;i<5;i++) { assertTrue(budget.acquire("one")); budget.release(false); }
        assertFalse(budget.acquire("one"));
        assertTrue(budget.acquire("two"));
    }
    @Test void newSessionsCannotBypassGlobalLimit() {
        for (int i=0;i<30;i++) { assertTrue(budget.acquire("session-"+i)); budget.release(false); }
        assertFalse(budget.acquire("new-session"));
    }
    @Test void providerFailurePausesFurtherCallsForFifteenMinutes() {
        assertTrue(budget.acquire("one")); budget.release(true);
        assertFalse(budget.acquire("two"));
        clock.now = clock.now.plusSeconds(900);
        assertTrue(budget.acquire("two"));
    }
    @Test void budgetResetsOnNextUtcDay() {
        for (int i=0;i<5;i++) { assertTrue(budget.acquire("one")); budget.release(false); }
        clock.now = clock.now.plus(Duration.ofDays(1));
        assertTrue(budget.acquire("one"));
    }
    static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-14T10:00:00Z");
        public ZoneId getZone() {return ZoneOffset.UTC;}
        public Clock withZone(ZoneId zone) {return this;}
        public Instant instant() {return now;}
    }
}
