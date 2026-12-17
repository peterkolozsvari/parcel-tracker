package hu.kolozsvaripeter.parceltracker.notification;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import java.net.URI;
import java.util.Optional;
import java.util.Properties;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailDispatcherTest {
    final EmailOutbox outbox = mock(EmailOutbox.class);
    final JavaMailSender sender = mock(JavaMailSender.class);
    final EmailDispatcher dispatcher = new EmailDispatcher(outbox, sender,
        new NotificationProperties("sender@example.test", URI.create("https://parcel.example")));
    final EmailOutbox.PendingEmail email = new EmailOutbox.PendingEmail(1L, "recipient@example.test", "Sikeres regisztráció", "Kedves Péter!", 0);

    @Test void sendsUtf8PlainTextToExactlyOneRecipientAndMarksSent() throws Exception {
        when(outbox.lockNext()).thenReturn(Optional.of(email));
        var message = new MimeMessage(Session.getInstance(new Properties()));
        when(sender.createMimeMessage()).thenReturn(message);
        assertTrue(dispatcher.dispatchNext());
        verify(sender).send(message);
        verify(outbox).markSent(1L);
        verify(outbox, never()).markFailure(any());
        message.saveChanges();
        assertEquals("sender@example.test", message.getFrom()[0].toString());
        assertEquals(1, message.getAllRecipients().length);
        assertEquals(email.recipient(), message.getAllRecipients()[0].toString());
        assertEquals(email.subject(), message.getSubject());
        assertEquals(email.body(), message.getContent());
        assertTrue(message.getContentType().toUpperCase().contains("UTF-8"));
        assertTrue(message.isMimeType("text/plain"));
    }
    @Test void smtpFailureRecordsRetryWithoutThrowingAndWithoutMarkingSent() {
        when(outbox.lockNext()).thenReturn(Optional.of(email));
        when(sender.createMimeMessage()).thenReturn(new MimeMessage(Session.getInstance(new Properties())));
        doThrow(new MailSendException("Simulated failure")).when(sender).send(any(MimeMessage.class));
        assertTrue(dispatcher.dispatchNext());
        verify(outbox).markFailure(email);
        verify(outbox, never()).markSent(anyLong());
    }
    @Test void emptyQueueDoesNotContactMailServer() {
        when(outbox.lockNext()).thenReturn(Optional.empty());
        assertFalse(dispatcher.dispatchNext());
        verifyNoInteractions(sender);
    }
}
