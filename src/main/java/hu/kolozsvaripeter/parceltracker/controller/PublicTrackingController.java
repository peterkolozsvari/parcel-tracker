package hu.kolozsvaripeter.parceltracker.controller;

import hu.kolozsvaripeter.parceltracker.dto.outgoing.PublicTrackingDto;
import hu.kolozsvaripeter.parceltracker.service.PublicTrackingService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tracking")
public class PublicTrackingController {
    private final PublicTrackingService service;
    public PublicTrackingController(PublicTrackingService service) { this.service = service; }

    @GetMapping("/{trackingNumber}")
    public ResponseEntity<PublicTrackingDto> getTracking(@PathVariable String trackingNumber) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.getTracking(trackingNumber));
    }
}
