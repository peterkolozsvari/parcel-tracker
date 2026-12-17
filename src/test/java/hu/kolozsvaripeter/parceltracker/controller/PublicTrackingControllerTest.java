package hu.kolozsvaripeter.parceltracker.controller;

import hu.kolozsvaripeter.parceltracker.dto.outgoing.PublicTrackingDto;
import hu.kolozsvaripeter.parceltracker.enums.ShipmentStatus;
import hu.kolozsvaripeter.parceltracker.exception.ShipmentNotFoundException;
import hu.kolozsvaripeter.parceltracker.service.PublicTrackingService;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import java.time.OffsetDateTime;
import java.util.List;
import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig({MyShipmentsControllerTest.TestConfig.class, PublicTrackingControllerTest.Config.class})
@WebAppConfiguration
class PublicTrackingControllerTest {
    @Autowired WebApplicationContext context;
    @Autowired PublicTrackingService service;
    @Autowired @Qualifier("springSecurityFilterChain") Filter filter;
    MockMvc mvc;
    @BeforeEach void setup() { reset(service); mvc=MockMvcBuilders.webAppContextSetup(context).addFilters(filter).build(); }

    @Test void anonymousUserGetsOnlyThePublicContractWithoutSessionOrCsrf() throws Exception {
        when(service.getTracking("AB123CD456")).thenReturn(new PublicTrackingDto("AB123CD456",ShipmentStatus.IN_TRANSIT,
            List.of(new PublicTrackingDto.Event(ShipmentStatus.REGISTERED,OffsetDateTime.parse("2026-12-14T10:00:00Z")))));
        mvc.perform(get("/api/tracking/AB123CD456")).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control",containsString("no-store")))
            .andExpect(jsonPath("$.*",hasSize(3))).andExpect(jsonPath("$.trackingNumber").value("AB123CD456"))
            .andExpect(jsonPath("$.status").value("IN_TRANSIT"))
            .andExpect(jsonPath("$.events[0].*",hasSize(2))).andExpect(jsonPath("$.events[0].status").value("REGISTERED"))
            .andExpect(jsonPath("$.events[0].occurredAt").isString())
            .andExpect(jsonPath("$.sender").doesNotExist()).andExpect(jsonPath("$.receiverName").doesNotExist())
            .andExpect(jsonPath("$.pickupAddress").doesNotExist()).andExpect(jsonPath("$.deliveryAddress").doesNotExist())
            .andExpect(jsonPath("$.parcels").doesNotExist()).andExpect(jsonPath("$.events[0].description").doesNotExist());
    }
    @Test void missingNumberReturnsTheStandard404() throws Exception {
        when(service.getTracking("AB123CD456")).thenThrow(new ShipmentNotFoundException("Internal details"));
        mvc.perform(get("/api/tracking/AB123CD456")).andExpect(status().isNotFound())
            .andExpect(jsonPath("$.errorCode").value("SHIPMENT_NOT_FOUND"))
            .andExpect(content().string(not(containsString("Internal details"))));
    }
    @Test void malformedNumberReturns400() throws Exception {
        when(service.getTracking("invalid")).thenThrow(new IllegalArgumentException("Invalid tracking number"));
        mvc.perform(get("/api/tracking/invalid")).andExpect(status().isBadRequest());
    }
    @Test void privateDetailsAndPrivateTrackingRemainProtected() throws Exception {
        for(String path:List.of("/api/shipments/1","/api/shipments/tracking/AB123CD456","/api/shipments/1/tracking-events","/api/tracking/AB123CD456/internal"))
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
    @Configuration static class Config {
        @Bean PublicTrackingService publicService() {return mock(PublicTrackingService.class);}
        @Bean PublicTrackingController publicController(PublicTrackingService service) {return new PublicTrackingController(service);}
    }
}
