package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.availability.AvailabilityUpdateRequest;
import com.evmap.dto.availability.ConnectorAvailabilityDto;
import com.evmap.security.SecurityUtils;
import com.evmap.service.AvailabilityEventPublisher;
import com.evmap.service.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AvailabilityApiController {

    private final AvailabilityService availabilityService;
    private final AvailabilityEventPublisher eventPublisher;

    public AvailabilityApiController(AvailabilityService availabilityService,
                                     AvailabilityEventPublisher eventPublisher) {
        this.availabilityService = availabilityService;
        this.eventPublisher = eventPublisher;
    }

    @GetMapping("/stations/{stationId}/availability")
    public ResponseEntity<ApiResponse<List<ConnectorAvailabilityDto>>> stationAvailability(@PathVariable Long stationId) {
        return ResponseEntity.ok(ApiResponse.ok(availabilityService.getStationAvailability(stationId)));
    }

    @GetMapping("/connectors/{connectorId}/availability")
    public ResponseEntity<ApiResponse<ConnectorAvailabilityDto>> connectorAvailability(@PathVariable Long connectorId) {
        return ResponseEntity.ok(ApiResponse.ok(availabilityService.getConnectorAvailability(connectorId)));
    }

    @PutMapping("/connectors/{connectorId}/availability")
    public ResponseEntity<ApiResponse<ConnectorAvailabilityDto>> updateConnectorAvailability(
            @PathVariable Long connectorId,
            @Valid @RequestBody AvailabilityUpdateRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        ConnectorAvailabilityDto updated = availabilityService.updateConnectorAvailability(
                userId, SecurityUtils.isAdmin(), connectorId, request);
        return ResponseEntity.ok(ApiResponse.ok("Connector availability updated.", updated));
    }

    @GetMapping(value = "/availability/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamAvailability() {
        return eventPublisher.subscribe();
    }
}
