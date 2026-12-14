package hu.kolozsvaripeter.parceltracker.dto.outgoing;

import hu.kolozsvaripeter.parceltracker.enums.ShipmentStatus;
import java.time.OffsetDateTime;
import java.util.List;

/** Deliberately separate from authenticated shipment details and internal history. */
public record PublicTrackingDto(String trackingNumber, ShipmentStatus status, List<Event> events) {
    public PublicTrackingDto { events = List.copyOf(events); }
    public record Event(ShipmentStatus status, OffsetDateTime occurredAt) {}
}
