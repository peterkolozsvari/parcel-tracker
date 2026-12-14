package hu.kolozsvaripeter.parceltracker.assistant;

import org.springframework.stereotype.Component;
import java.time.*;
import java.util.HashMap;
import java.util.Map;

/** Bounded per-process budget. A fresh browser session cannot bypass the global daily limit. */
@Component
public class AssistantBudget {
    private final AssistantProperties properties;
    private final Clock clock;
    private LocalDate day;
    private int total;
    private boolean active;
    private Instant pausedUntil = Instant.MIN;
    private final Map<String, Integer> sessions = new HashMap<>();

    @org.springframework.beans.factory.annotation.Autowired
    public AssistantBudget(AssistantProperties properties) { this(properties, Clock.systemUTC()); }
    AssistantBudget(AssistantProperties properties, Clock clock) { this.properties = properties; this.clock = clock; }

    public synchronized boolean acquire(String session) {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(day)) { day = today; total = 0; sessions.clear(); }
        if (active || clock.instant().isBefore(pausedUntil) || total >= properties.dailyLimit() || sessions.getOrDefault(session, 0) >= 5) return false;
        active = true; total++; sessions.merge(session, 1, Integer::sum);
        return true;
    }
    public synchronized void release(boolean failed) {
        active = false;
        if (failed) pausedUntil = clock.instant().plus(Duration.ofMinutes(15));
    }
}
