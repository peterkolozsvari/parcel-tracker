package hu.kolozsvaripeter.parceltracker.notification;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Repository
public class EmailOutbox {
    static final int MAX_ATTEMPTS = 5;
    private final JdbcTemplate jdbc;

    public EmailOutbox(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    // The notification and the business operation must commit or roll back together.
    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String recipient, String subject, String body) {
        jdbc.update("INSERT INTO email_outbox (recipient, subject, body) VALUES (?, ?, ?)", recipient, subject, body);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<PendingEmail> lockNext() {
        return jdbc.query("""
                SELECT id, recipient, subject, body, attempts FROM email_outbox
                WHERE sent_at IS NULL AND attempts < ? AND next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY next_attempt_at, id LIMIT 1 FOR UPDATE SKIP LOCKED
                """, (row, index) -> new PendingEmail(row.getLong("id"), row.getString("recipient"),
                row.getString("subject"), row.getString("body"), row.getInt("attempts")), MAX_ATTEMPTS).stream().findFirst();
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markSent(long id) {
        jdbc.update("UPDATE email_outbox SET sent_at = CURRENT_TIMESTAMP, attempts = attempts + 1 WHERE id = ?", id);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markFailure(PendingEmail email) {
        long delaySeconds = 60L << email.attempts();
        jdbc.update("""
                UPDATE email_outbox SET attempts = attempts + 1,
                next_attempt_at = CURRENT_TIMESTAMP + (? * INTERVAL '1 second') WHERE id = ?
                """, delaySeconds, email.id());
    }

    public record PendingEmail(long id, String recipient, String subject, String body, int attempts) {}
}
