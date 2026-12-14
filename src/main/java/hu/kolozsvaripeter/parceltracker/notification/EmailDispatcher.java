package hu.kolozsvaripeter.parceltracker.notification;

import jakarta.mail.MessagingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;

@Service
public class EmailDispatcher {
    private static final Logger log = LoggerFactory.getLogger(EmailDispatcher.class);
    private final EmailOutbox outbox;
    private final JavaMailSender sender;
    private final NotificationProperties properties;

    public EmailDispatcher(EmailOutbox outbox, JavaMailSender sender, NotificationProperties properties) {
        this.outbox = outbox;
        this.sender = sender;
        this.properties = properties;
    }

    // One bounded SMTP attempt per transaction. The lock prevents concurrent workers sending the same row.
    @Transactional
    public boolean dispatchNext() {
        var pending = outbox.lockNext();
        if (pending.isEmpty()) return false;
        var email = pending.get();
        try {
            var message = sender.createMimeMessage();
            var helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
            helper.setFrom(properties.from());
            helper.setTo(email.recipient());
            helper.setSubject(email.subject());
            helper.setText(email.body(), false);
            sender.send(message);
        } catch (MailException | MessagingException exception) {
            outbox.markFailure(email);
            // Do not log addresses, message bodies, SMTP credentials or server responses.
            log.warn("Email notification {} failed, attempt {}/{} ({})", email.id(), email.attempts() + 1,
                    EmailOutbox.MAX_ATTEMPTS, exception.getClass().getSimpleName());
            return true;
        }
        outbox.markSent(email.id());
        return true;
    }
}
