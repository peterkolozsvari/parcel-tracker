package hu.kolozsvaripeter.parceltracker.service;

import hu.kolozsvaripeter.parceltracker.dto.outgoing.PublicTrackingDto;
import hu.kolozsvaripeter.parceltracker.exception.ShipmentNotFoundException;
import hu.kolozsvaripeter.parceltracker.repository.ShipmentRepository;
import hu.kolozsvaripeter.parceltracker.repository.TrackingEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@Transactional(readOnly = true)
public class PublicTrackingService {
    private static final Pattern TRACKING_NUMBER = Pattern.compile("[A-HJ-NP-Z1-9]{10}");
    private final ShipmentRepository shipments;
    private final TrackingEventRepository events;

    public PublicTrackingService(ShipmentRepository shipments, TrackingEventRepository events) {
        this.shipments = shipments;
        this.events = events;
    }

    public PublicTrackingDto getTracking(String input) {
        String number = input == null ? "" : input.strip().toUpperCase(Locale.ROOT);
        if (!TRACKING_NUMBER.matcher(number).matches()) {
            throw new IllegalArgumentException("Invalid tracking number");
        }
        var shipment = shipments.findByTrackingNumber(number)
                .orElseThrow(() -> new ShipmentNotFoundException("Shipment not found"));
        var history = events.findAllByShipmentIdOrderByOccurredAtAscIdAsc(shipment.getId()).stream()
                .map(event -> new PublicTrackingDto.Event(event.getStatus(), event.getOccurredAt())).toList();
        return new PublicTrackingDto(shipment.getTrackingNumber(), shipment.getStatus(), history);
    }
}
