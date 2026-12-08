package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.ConnectorDto;
import com.evmap.dto.station.StationDetailDto;
import com.evmap.dto.station.StationSearchFilter;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.security.CustomUserDetails;
import com.evmap.security.SecurityUtils;
import com.evmap.service.StationQueryService;
import com.evmap.service.StationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/stations")
public class PublicStationApiController {

    private final StationService stationService;
    private final StationQueryService stationQueryService;

    public PublicStationApiController(StationService stationService, StationQueryService stationQueryService) {
        this.stationService = stationService;
        this.stationQueryService = stationQueryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponse<StationSummaryDto>>> listStations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Double userLat,
            @RequestParam(required = false) Double userLng) {
        return ResponseEntity.ok(ApiResponse.ok(stationService.getApprovedStations(page, size, userLat, userLng)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StationDetailDto>> getStation(
            @PathVariable Long id,
            @RequestParam(required = false) Double userLat,
            @RequestParam(required = false) Double userLng) {
        Long userId = SecurityUtils.getCurrentUserDetails().map(CustomUserDetails::getId).orElse(null);
        return ResponseEntity.ok(ApiResponse.ok(
                stationService.getStationDetail(id, userId, SecurityUtils.isAdmin(), userLat, userLng)));
    }

    @GetMapping("/{id}/connectors")
    public ResponseEntity<ApiResponse<List<ConnectorDto>>> getStationConnectors(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(stationService.getStationConnectors(id)));
    }

    @GetMapping("/nearby")
    public ResponseEntity<ApiResponse<List<StationSummaryDto>>> getNearbyStations(
            @RequestParam double lat,
            @RequestParam double lng,
            @RequestParam(defaultValue = "25") double radiusKm,
            @ModelAttribute StationSearchFilter filter) {
        return ResponseEntity.ok(ApiResponse.ok(stationQueryService.findNearby(lat, lng, radiusKm, filter)));
    }

    @GetMapping("/bbox")
    public ResponseEntity<ApiResponse<List<StationSummaryDto>>> getStationsInBoundingBox(
            @RequestParam double minLat,
            @RequestParam double maxLat,
            @RequestParam double minLng,
            @RequestParam double maxLng,
            @RequestParam(required = false) Double userLat,
            @RequestParam(required = false) Double userLng,
            @ModelAttribute StationSearchFilter filter) {
        return ResponseEntity.ok(ApiResponse.ok(
                stationQueryService.findInBoundingBox(minLat, maxLat, minLng, maxLng, userLat, userLng, filter)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<PagedResponse<StationSummaryDto>>> searchStations(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String connectorType,
            @RequestParam(required = false) String chargingType,
            @RequestParam(required = false) String speedTier,
            @RequestParam(required = false) BigDecimal minPowerKw,
            @RequestParam(required = false) BigDecimal maxPowerKw,
            @RequestParam(required = false) BigDecimal maxPricePerKwh,
            @RequestParam(required = false) Boolean availableOnly,
            @RequestParam(required = false) Boolean openNow,
            @RequestParam(required = false) Boolean reservationOnly,
            @RequestParam(required = false) Double userLat,
            @RequestParam(required = false) Double userLng,
            @RequestParam(required = false) Double radiusKm,
            @RequestParam(defaultValue = "distance") String sortBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        StationSearchFilter filter = new StationSearchFilter();
        filter.setQuery(query);
        filter.setCity(city);
        filter.setState(state);
        filter.setConnectorType(connectorType);
        filter.setChargingType(chargingType);
        filter.setSpeedTier(speedTier);
        filter.setMinPowerKw(minPowerKw);
        filter.setMaxPowerKw(maxPowerKw);
        filter.setMaxPricePerKwh(maxPricePerKwh);
        filter.setAvailableOnly(availableOnly);
        filter.setOpenNow(openNow);
        filter.setReservationOnly(reservationOnly);
        filter.setUserLat(userLat);
        filter.setUserLng(userLng);
        filter.setRadiusKm(radiusKm);
        filter.setSortBy(sortBy);
        filter.setPage(page);
        filter.setSize(size);
        return ResponseEntity.ok(ApiResponse.ok(stationQueryService.searchStations(filter)));
    }

    @GetMapping("/cities")
    public ResponseEntity<ApiResponse<List<String>>> getCities() {
        return ResponseEntity.ok(ApiResponse.ok(stationService.getApprovedCities()));
    }

    @GetMapping("/states")
    public ResponseEntity<ApiResponse<List<String>>> getStates() {
        return ResponseEntity.ok(ApiResponse.ok(stationService.getApprovedStates()));
    }
}
