package hu.kolozsvaripeter.parceltracker.notification;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.notifications.enabled", havingValue = "true")
public class EmailScheduler {
    private final EmailDispatcher dispatcher;
    public EmailScheduler(EmailDispatcher dispatcher) { this.dispatcher = dispatcher; }

    @Scheduled(fixedDelayString = "${app.notifications.poll-delay-ms:10000}", initialDelayString = "${app.notifications.poll-delay-ms:10000}")
    public void deliverPendingEmails() {
        for (int i = 0; i < 10 && dispatcher.dispatchNext(); i++) {
            // Process a small batch, releasing the database transaction after each message.
        }
    }
}
