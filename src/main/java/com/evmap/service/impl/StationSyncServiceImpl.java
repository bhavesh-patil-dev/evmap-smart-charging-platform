package com.evmap.service.impl;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.sync.SyncLogDto;
import com.evmap.dto.sync.SyncRequest;
import com.evmap.entity.*;
import com.evmap.entity.enums.*;
import com.evmap.exception.ExternalServiceException;
import com.evmap.integration.openchargemap.OpenChargeMapClient;
import com.evmap.repository.*;
import com.evmap.service.StationSyncService;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
public class StationSyncServiceImpl implements StationSyncService {

    private static final Logger log = LoggerFactory.getLogger(StationSyncServiceImpl.class);

    private static final Map<String, double[]> CITY_COORDS = Map.ofEntries(
            Map.entry("pune", new double[]{18.5204, 73.8567}),
            Map.entry("mumbai", new double[]{19.0760, 72.8777}),
            Map.entry("nashik", new double[]{19.9975, 73.7898}),
            Map.entry("nagpur", new double[]{21.1458, 79.0882}),
            Map.entry("jalgaon", new double[]{21.0077, 75.5626}),
            Map.entry("chhatrapati sambhajinagar", new double[]{19.8762, 75.3433}),
            Map.entry("aurangabad", new double[]{19.8762, 75.3433}),
            Map.entry("bengaluru", new double[]{12.9716, 77.5946}),
            Map.entry("delhi", new double[]{28.6139, 77.2090}),
            Map.entry("hyderabad", new double[]{17.3850, 78.4867}),
            Map.entry("chennai", new double[]{13.0827, 80.2707})
    );

    private final OpenChargeMapClient ocmClient;
    private final ChargingStationRepository stationRepository;
    private final StationOperatorRepository operatorRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final ExternalDataSourceRepository externalDataSourceRepository;
    private final StationSyncLogRepository syncLogRepository;
    private final UserRepository userRepository;

    public StationSyncServiceImpl(OpenChargeMapClient ocmClient,
                                  ChargingStationRepository stationRepository,
                                  StationOperatorRepository operatorRepository,
                                  ChargingConnectorRepository connectorRepository,
                                  ConnectorAvailabilityRepository availabilityRepository,
                                  ExternalDataSourceRepository externalDataSourceRepository,
                                  StationSyncLogRepository syncLogRepository,
                                  UserRepository userRepository) {
        this.ocmClient = ocmClient;
        this.stationRepository = stationRepository;
        this.operatorRepository = operatorRepository;
        this.connectorRepository = connectorRepository;
        this.availabilityRepository = availabilityRepository;
        this.externalDataSourceRepository = externalDataSourceRepository;
        this.syncLogRepository = syncLogRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public SyncLogDto syncOpenChargeMap(SyncRequest request, Long triggeredByUserId, String syncMode) {
        SyncRequest req = request != null ? request : new SyncRequest();
        StationSyncLog syncLog = new StationSyncLog();
        syncLog.setSourceCode("OPEN_CHARGE_MAP");
        syncLog.setSource(externalDataSourceRepository.findBySourceCode("OPEN_CHARGE_MAP").orElse(null));
        syncLog.setTargetState(req.getState());
        syncLog.setTargetCity(req.getCity());
        syncLog.setSyncMode(syncMode != null ? syncMode : "MANUAL");
        syncLog.setStartedAt(LocalDateTime.now());
        if (triggeredByUserId != null) {
            userRepository.findById(triggeredByUserId).ifPresent(syncLog::setTriggeredBy);
        }

        if (!ocmClient.isApiKeyConfigured()) {
            syncLog.setStatus(SyncStatus.SKIPPED_NO_KEY);
            syncLog.setErrorMessage("OCM_API_KEY is not configured. Previously stored stations remain active.");
            syncLog.setCompletedAt(LocalDateTime.now());
            return toDto(syncLogRepository.save(syncLog));
        }

        Double lat = req.getLatitude();
        Double lng = req.getLongitude();
        if ((lat == null || lng == null) && req.getCity() != null && !req.getCity().isBlank()) {
            double[] coords = CITY_COORDS.get(req.getCity().trim().toLowerCase());
            if (coords != null) {
                lat = coords[0];
                lng = coords[1];
            }
        }

        try {
            JsonNode pois = ocmClient.fetchStations(lat, lng, req.getRadiusKm(),
                    req.getMaxResults() != null ? req.getMaxResults() : 100);
            if (pois == null || !pois.isArray()) {
                syncLog.setStatus(SyncStatus.SUCCESS);
                syncLog.setCompletedAt(LocalDateTime.now());
                return toDto(syncLogRepository.save(syncLog));
            }

            syncLog.setFetchedCount(pois.size());
            int imported = 0;
            int updated = 0;
            int skipped = 0;
            int failed = 0;

            for (JsonNode poi : pois) {
                try {
                    UpsertOutcome outcome = processOcmPoi(poi, req, syncLog.getSource());
                    switch (outcome) {
                        case IMPORTED -> imported++;
                        case UPDATED -> updated++;
                        case SKIPPED -> skipped++;
                    }
                } catch (Exception ex) {
                    failed++;
                    log.debug("Failed to process OCM POI: {}", ex.getMessage());
                }
            }

            syncLog.setImportedCount(imported);
            syncLog.setUpdatedCount(updated);
            syncLog.setSkippedCount(skipped);
            syncLog.setFailedCount(failed);
            syncLog.setStatus(failed > 0 && (imported + updated) > 0 ? SyncStatus.PARTIAL
                    : (failed > 0 && imported + updated == 0 ? SyncStatus.FAILED : SyncStatus.SUCCESS));
            syncLog.setCompletedAt(LocalDateTime.now());
            return toDto(syncLogRepository.save(syncLog));
        } catch (ExternalServiceException ex) {
            syncLog.setStatus(SyncStatus.FAILED);
            syncLog.setErrorMessage(ex.getMessage());
            syncLog.setCompletedAt(LocalDateTime.now());
            return toDto(syncLogRepository.save(syncLog));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<SyncLogDto> getSyncLogs(int page, int size) {
        Page<StationSyncLog> p = syncLogRepository.findAllByOrderByStartedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
        return PagedResponse.from(p.map(this::toDto));
    }

    @Override
    @Transactional(readOnly = true)
    public SyncLogDto getLatestSyncLog() {
        return syncLogRepository.findTopByOrderByStartedAtDesc().map(this::toDto).orElse(null);
    }

    private UpsertOutcome processOcmPoi(JsonNode poi, SyncRequest filter, ExternalDataSource source) {
        String extId = poi.path("ID").asText("");
        JsonNode addr = poi.path("AddressInfo");
        String title = addr.path("Title").asText("").trim();
        if (extId.isEmpty() || title.isEmpty() || !addr.hasNonNull("Latitude") || !addr.hasNonNull("Longitude")) {
            return UpsertOutcome.SKIPPED;
        }

        double latVal = addr.path("Latitude").asDouble();
        double lngVal = addr.path("Longitude").asDouble();
        if (latVal < -90 || latVal > 90 || lngVal < -180 || lngVal > 180) {
            return UpsertOutcome.SKIPPED;
        }

        String town = textOrNull(addr, "Town");
        String state = textOrNull(addr, "StateOrProvince");
        if (filter.getState() != null && !filter.getState().isBlank() && state != null
                && !state.toLowerCase().contains(filter.getState().trim().toLowerCase())) {
            return UpsertOutcome.SKIPPED;
        }
        if (filter.getCity() != null && !filter.getCity().isBlank() && town != null
                && !town.toLowerCase().contains(filter.getCity().trim().toLowerCase())) {
            return UpsertOutcome.SKIPPED;
        }

        Optional<ChargingStation> existingOpt = stationRepository
                .findBySourceTypeAndExternalStationId(StationSourceType.OPEN_CHARGE_MAP, extId);

        ChargingStation station = existingOpt.orElseGet(ChargingStation::new);
        boolean isNew = existingOpt.isEmpty();

        station.setStationName(truncate(title, 200));
        String operatorName = textOrNull(poi.path("OperatorInfo"), "Title");
        if (operatorName == null) operatorName = "Open Charge Map Network";
        station.setOperatorName(truncate(operatorName, 150));
        final String finalOpName = station.getOperatorName();
        station.setOperator(operatorRepository.findByNameIgnoreCase(finalOpName).orElseGet(() -> {
            StationOperator op = new StationOperator();
            op.setName(finalOpName);
            return operatorRepository.save(op);
        }));

        String line1 = textOrNull(addr, "AddressLine1");
        String line2 = textOrNull(addr, "AddressLine2");
        String fullAddress = line1 != null ? (line2 != null ? line1 + ", " + line2 : line1) : title;
        station.setAddress(truncate(fullAddress, 350));
        station.setCity(truncate(town != null ? town : (filter.getCity() != null && !filter.getCity().isBlank() ? filter.getCity() : "India"), 100));
        station.setState(truncate(state != null ? state : (filter.getState() != null && !filter.getState().isBlank() ? filter.getState() : "India"), 100));
        station.setPostalCode(truncate(textOrNull(addr, "Postcode"), 20));
        station.setCountry("India");
        station.setLatitude(BigDecimal.valueOf(latVal).setScale(7, RoundingMode.HALF_UP));
        station.setLongitude(BigDecimal.valueOf(lngVal).setScale(7, RoundingMode.HALF_UP));
        station.setContactPhone(truncate(textOrNull(addr, "ContactTelephone1"), 30));
        station.setContactEmail(truncate(textOrNull(addr, "ContactEmail"), 160));
        station.setVerificationStatus(VerificationStatus.APPROVED);
        station.setSourceType(StationSourceType.OPEN_CHARGE_MAP);
        station.setExternalSource(source);
        station.setExternalStationId(extId);
        station.setDemo(false);
        station.setReservationSupported(false);

        boolean isOperational = poi.path("StatusType").path("IsOperational").asBoolean(true);
        station.setOperationalStatus(isOperational ? OperationalStatus.ACTIVE : OperationalStatus.TEMPORARILY_CLOSED);
        station.setLastUpdated(LocalDateTime.now());

        ChargingStation saved = stationRepository.save(station);

        // Sync connectors on initial import (or if none stored yet)
        if (isNew || connectorRepository.findByStationIdOrderByIdAsc(saved.getId()).isEmpty()) {
            JsonNode connections = poi.path("Connections");
            if (connections.isArray()) {
                for (JsonNode conn : connections) {
                    String connType = textOrNull(conn.path("ConnectionType"), "Title");
                    if (connType == null) connType = "Standard EV";
                    BigDecimal kw = conn.hasNonNull("PowerKW")
                            ? BigDecimal.valueOf(conn.path("PowerKW").asDouble()).setScale(2, RoundingMode.HALF_UP)
                            : BigDecimal.valueOf(22.00);
                    int qty = conn.hasNonNull("Quantity") ? Math.max(1, conn.path("Quantity").asInt(1)) : 1;
                    int currentTypeId = conn.path("CurrentTypeID").asInt(10);
                    ChargingType cType = (currentTypeId == 30 || kw.compareTo(BigDecimal.valueOf(25)) >= 0)
                            ? ChargingType.DC : ChargingType.AC;

                    ChargingConnector cc = new ChargingConnector();
                    cc.setStation(saved);
                    cc.setConnectorType(truncate(connType, 60));
                    cc.setChargingType(cType);
                    cc.setPowerKw(kw);
                    cc.setQuantity(qty);
                    cc.setReservationSupported(false);
                    ChargingConnector savedConn = connectorRepository.save(cc);

                    ConnectorAvailability av = new ConnectorAvailability();
                    av.setConnector(savedConn);
                    // Honest availability: OCM static directory does not guarantee live charger occupancy
                    av.setStatus(isOperational ? AvailabilityStatus.UNKNOWN : AvailabilityStatus.UNAVAILABLE);
                    av.setAvailableUnits(0);
                    av.setDataSource(AvailabilityDataSource.EXTERNAL_PROVIDER);
                    av.setSimulated(false);
                    av.setLastUpdated(LocalDateTime.now());
                    availabilityRepository.save(av);
                }
            }
        }

        return isNew ? UpsertOutcome.IMPORTED : UpsertOutcome.UPDATED;
    }

    private String textOrNull(JsonNode node, String field) {
        if (node == null || node.isMissingNode() || !node.hasNonNull(field)) return null;
        String v = node.path(field).asText("").trim();
        return v.isEmpty() ? null : v;
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }

    private SyncLogDto toDto(StationSyncLog logEntity) {
        SyncLogDto dto = new SyncLogDto();
        dto.setId(logEntity.getId());
        dto.setSourceCode(logEntity.getSourceCode());
        dto.setTargetState(logEntity.getTargetState());
        dto.setTargetCity(logEntity.getTargetCity());
        dto.setSyncMode(logEntity.getSyncMode());
        dto.setStatus(logEntity.getStatus().name());
        dto.setFetchedCount(logEntity.getFetchedCount());
        dto.setImportedCount(logEntity.getImportedCount());
        dto.setUpdatedCount(logEntity.getUpdatedCount());
        dto.setSkippedCount(logEntity.getSkippedCount());
        dto.setFailedCount(logEntity.getFailedCount());
        dto.setErrorMessage(logEntity.getErrorMessage());
        dto.setStartedAt(logEntity.getStartedAt());
        dto.setCompletedAt(logEntity.getCompletedAt());
        return dto;
    }

    private enum UpsertOutcome {
        IMPORTED, UPDATED, SKIPPED
    }
}
