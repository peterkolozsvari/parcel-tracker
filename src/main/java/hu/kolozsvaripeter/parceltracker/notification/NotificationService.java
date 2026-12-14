package hu.kolozsvaripeter.parceltracker.notification;

import hu.kolozsvaripeter.parceltracker.dto.incoming.CreateAddressDto;
import hu.kolozsvaripeter.parceltracker.dto.incoming.CreateShipmentDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class NotificationService {
    private final EmailOutbox outbox;
    private final NotificationProperties properties;

    public NotificationService(EmailOutbox outbox, NotificationProperties properties) {
        this.outbox = outbox;
        this.properties = properties;
    }

    public void registrationSucceeded(String email, String fullName) {
        String body = """
                Kedves %s!

                Sikeresen regisztráltál a ParcelTrackerbe.
                Mostantól feladhatod és követheted a küldeményeidet, valamint elmentheted a feladási címedet.

                Bejelentkezés: %s

                Ha nem te regisztráltál, ne jelentkezz be és ne ossz meg semmilyen adatot.

                Üdvözlettel:
                ParcelTracker
                """.formatted(fullName, properties.frontendLink("/auth/login"));
        outbox.enqueue(email, "Sikeres regisztráció – ParcelTracker", body);
    }

    public void shipmentCreated(String email, String fullName, String trackingNumber, CreateShipmentDto command) {
        StringBuilder parcels = new StringBuilder();
        for (int i = 0; i < command.parcels().size(); i++) {
            var parcel = command.parcels().get(i);
            parcels.append("%d. csomag: %s kg; törékeny: %s".formatted(i + 1, parcel.weight().toPlainString(), parcel.fragile() ? "igen" : "nem"));
            if (parcel.description() != null && !parcel.description().isBlank()) parcels.append("; leírás: ").append(parcel.description());
            parcels.append("\n");
        }
        String body = """
                Kedves %s!

                A küldeményedet sikeresen rögzítettük.
                Követési szám: %s
                Állapot: Rögzítve

                Címzett: %s
                Felvételi cím: %s
                Kézbesítési cím: %s

                Csomagok (%d db):
                %s
                Csomagkövetés: %s

                A küldemény rögzítése még nem jelenti azt, hogy a futár átvette a csomagot.

                Üdvözlettel:
                ParcelTracker
                """.formatted(fullName, trackingNumber, command.receiverName(), address(command.pickupAddress()),
                address(command.deliveryAddress()), command.parcels().size(), parcels,
                properties.frontendLink("/tracking/" + trackingNumber));
        // Only the authenticated sender receives the confirmation.
        outbox.enqueue(email, "Küldeményedet rögzítettük – ParcelTracker", body);
    }

    private String address(CreateAddressDto address) {
        String door = address.door() == null || address.door().isBlank() ? "" : ", " + address.door();
        return "%s, %s %s, %s %s%s".formatted(address.country(), address.postalCode(), address.city(), address.street(), address.houseNumber(), door);
    }
}
