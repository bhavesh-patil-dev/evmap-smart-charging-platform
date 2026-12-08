package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.station.*;
import com.evmap.security.SecurityUtils;
import com.evmap.service.StationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/owner/stations")
public class OwnerStationApiController {

    private final StationService stationService;

    public OwnerStationApiController(StationService stationService) {
        this.stationService = stationService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<StationSummaryDto>>> myStations() {
        Long ownerId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(stationService.getOwnerStations(ownerId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StationDetailDto>> createStation(@Valid @RequestBody StationSaveRequest request) {
        Long ownerId = SecurityUtils.requireCurrentUserId();
        StationDetailDto created = stationService.createOwnerStation(ownerId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Station submitted for administrator verification.", created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<StationDetailDto>> updateStation(
            @PathVariable Long id,
            @Valid @RequestBody StationSaveRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        StationDetailDto updated = stationService.updateOwnerStation(userId, SecurityUtils.isAdmin(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Station updated successfully.", updated));
    }

    @PutMapping("/{id}/operational-status")
    public ResponseEntity<ApiResponse<StationDetailDto>> updateOperationalStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityUtils.requireCurrentUserId();
        String status = body.getOrDefault("operationalStatus", "ACTIVE");
        StationDetailDto updated = stationService.updateOperationalStatus(userId, SecurityUtils.isAdmin(), id, status);
        return ResponseEntity.ok(ApiResponse.ok("Station operational status updated.", updated));
    }

    @PostMapping("/{id}/connectors")
    public ResponseEntity<ApiResponse<ConnectorDto>> addConnector(
            @PathVariable Long id,
            @Valid @RequestBody ConnectorRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        ConnectorDto created = stationService.addConnector(userId, SecurityUtils.isAdmin(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Connector added successfully.", created));
    }

    @PostMapping("/{id}/images")
    public ResponseEntity<ApiResponse<StationImageDto>> uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "caption", required = false) String caption,
            @RequestParam(value = "primary", defaultValue = "false") boolean primary) {
        Long userId = SecurityUtils.requireCurrentUserId();
        StationImageDto image = stationService.uploadStationImage(userId, SecurityUtils.isAdmin(), id, file, caption, primary);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Image uploaded successfully.", image));
    }
}
