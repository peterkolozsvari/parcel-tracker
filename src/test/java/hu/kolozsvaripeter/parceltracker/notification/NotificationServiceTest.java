package hu.kolozsvaripeter.parceltracker.notification;

import hu.kolozsvaripeter.parceltracker.dto.incoming.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationServiceTest {
    final EmailOutbox outbox = mock(EmailOutbox.class);
    final NotificationProperties properties = new NotificationProperties("sender@example.test", URI.create("https://parcel.example/app/"));
    final NotificationService service = new NotificationService(outbox, properties);

    @Test void welcomeEmailContainsNameAndLoginLinkButNoPassword() {
        service.registrationSucceeded("recipient@example.test", "Árvíztűrő Péter");
        var body = ArgumentCaptor.forClass(String.class);
        verify(outbox).enqueue(eq("recipient@example.test"), eq("Sikeres regisztráció – ParcelTracker"), body.capture());
        assertTrue(body.getValue().contains("Árvíztűrő Péter"));
        assertTrue(body.getValue().contains("https://parcel.example/app/auth/login"));
        assertFalse(body.getValue().contains("jelszó:"));
    }
    @Test void shipmentEmailContainsSnapshotAddressesParcelsAndPublicTrackingLink() {
        var pickup = new CreateAddressDto("Magyarország", "1211", "Budapest", "Fő utca", "1", "2/3");
        var delivery = new CreateAddressDto("Magyarország", "7621", "Pécs", "Kis utca", "12", null);
        var command = new CreateShipmentDto(1L, pickup, "Címzett", delivery, List.of(
            new CreateParcelDto(new BigDecimal("1.25"), "Könyvek", true),
            new CreateParcelDto(new BigDecimal("2.00"), null, false)));
        service.shipmentCreated("sender@example.test", "Feladó", "AB123CD456", command);
        var body = ArgumentCaptor.forClass(String.class);
        verify(outbox).enqueue(eq("sender@example.test"), eq("Küldeményedet rögzítettük – ParcelTracker"), body.capture());
        for (String expected : List.of("Címzett", "1211 Budapest", "Fő utca 1, 2/3", "7621 Pécs", "1.25 kg", "törékeny: igen", "törékeny: nem", "Könyvek", "Csomagok (2 db)", "https://parcel.example/app/tracking/AB123CD456")) {
            assertTrue(body.getValue().contains(expected), expected);
        }
        assertFalse(body.getValue().contains("null"));
        assertFalse(body.getValue().contains("/shipments/"));
    }
    @Test void invalidFrontendUrlIsRejectedBeforeSendingEmails() {
        for (String url : List.of("relative/path", "javascript:alert(1)", "https://user:password@example.test", "https://example.test?x=1", "https://example.test/#fragment")) {
            assertThrows(IllegalArgumentException.class, () -> new NotificationProperties("sender@example.test", URI.create(url)));
        }
    }
}
