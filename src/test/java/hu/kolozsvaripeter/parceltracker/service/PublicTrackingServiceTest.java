package hu.kolozsvaripeter.parceltracker.service;

import hu.kolozsvaripeter.parceltracker.domain.*;
import hu.kolozsvaripeter.parceltracker.dto.outgoing.PublicTrackingDto;
import hu.kolozsvaripeter.parceltracker.enums.ShipmentStatus;
import hu.kolozsvaripeter.parceltracker.exception.ShipmentNotFoundException;
import hu.kolozsvaripeter.parceltracker.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.OffsetDateTime;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PublicTrackingServiceTest {
    @Mock ShipmentRepository shipments;
    @Mock TrackingEventRepository events;
    @InjectMocks PublicTrackingService service;

    @Test void exposesOnlyStatusesAndTimesEvenWhenEntitiesContainPersonalData() {
        Shipment shipment = new Shipment(); shipment.setId(1L); shipment.setTrackingNumber("AB123CD456");
        shipment.setStatus(ShipmentStatus.IN_TRANSIT); shipment.setReceiverName("Private recipient");
        User sender = new User(); sender.setFullName("Private sender"); sender.setEmail("private@example.test");
        shipment.setSender(sender);
        var first = event(ShipmentStatus.REGISTERED, "2026-12-14T09:00:00Z");
        var second = event(ShipmentStatus.IN_TRANSIT, "2026-12-14T10:00:00Z");
        when(shipments.findByTrackingNumber("AB123CD456")).thenReturn(Optional.of(shipment));
        when(events.findAllByShipmentIdOrderByOccurredAtAscIdAsc(1L)).thenReturn(List.of(first,second));
        var result = service.getTracking(" ab123cd456 ");
        assertEquals("AB123CD456", result.trackingNumber()); assertEquals(ShipmentStatus.IN_TRANSIT,result.status());
        assertEquals(List.of(ShipmentStatus.REGISTERED,ShipmentStatus.IN_TRANSIT),result.events().stream().map(PublicTrackingDto.Event::status).toList());
        assertEquals(first.getOccurredAt(),result.events().getFirst().occurredAt());
        assertEquals(Set.of("trackingNumber","status","events"),components(PublicTrackingDto.class));
        assertEquals(Set.of("status","occurredAt"),components(PublicTrackingDto.Event.class));
    }
    @ParameterizedTest @NullAndEmptySource
    @ValueSource(strings={"../users", "AB123", "AB123CD4567", "AB123CD450", "AB123CD45O", "AB123CD45I", "AB123 CD456", "AB123CD45'"})
    void invalidNumbersNeverReachTheDatabase(String number) {
        assertThrows(IllegalArgumentException.class,()->service.getTracking(number));
        verifyNoInteractions(shipments,events);
    }
    @Test void missingShipmentIsNotFoundAndDoesNotReadHistory() {
        when(shipments.findByTrackingNumber("AB123CD456")).thenReturn(Optional.empty());
        assertThrows(ShipmentNotFoundException.class,()->service.getTracking("AB123CD456"));
        verifyNoInteractions(events);
    }
    private TrackingEvent event(ShipmentStatus status,String time) {
        TrackingEvent event=new TrackingEvent();event.setStatus(status);org.springframework.test.util.ReflectionTestUtils.setField(event,"occurredAt",OffsetDateTime.parse(time));
        event.setDescription("PRIVATE delivery note with phone and address");return event;
    }
    private Set<String> components(Class<?> record) {
        return Arrays.stream(record.getRecordComponents()).map(java.lang.reflect.RecordComponent::getName).collect(java.util.stream.Collectors.toSet());
    }
}
