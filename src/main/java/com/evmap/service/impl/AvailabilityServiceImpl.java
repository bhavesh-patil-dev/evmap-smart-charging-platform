package com.evmap.service.impl;

import com.evmap.dto.availability.AvailabilityUpdateRequest;
import com.evmap.dto.availability.ConnectorAvailabilityDto;
import com.evmap.entity.ChargingConnector;
import com.evmap.entity.ChargingStation;
import com.evmap.entity.ConnectorAvailability;
import com.evmap.entity.User;
import com.evmap.entity.enums.AvailabilityDataSource;
import com.evmap.entity.enums.AvailabilityStatus;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.exception.UnauthorizedActionException;
import com.evmap.repository.ChargingConnectorRepository;
import com.evmap.repository.ChargingStationRepository;
import com.evmap.repository.ConnectorAvailabilityRepository;
import com.evmap.repository.UserRepository;
import com.evmap.service.AvailabilityEventPublisher;
import com.evmap.service.AvailabilityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AvailabilityServiceImpl implements AvailabilityService {

    private final ChargingConnectorRepository connectorRepository;
    private final ChargingStationRepository stationRepository;
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;
    private final AvailabilityEventPublisher eventPublisher;

    public AvailabilityServiceImpl(ChargingConnectorRepository connectorRepository,
                                   ChargingStationRepository stationRepository,
                                   ConnectorAvailabilityRepository availabilityRepository,
                                   UserRepository userRepository,
                                   AvailabilityEventPublisher eventPublisher) {
        this.connectorRepository = connectorRepository;
        this.stationRepository = stationRepository;
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public ConnectorAvailabilityDto getConnectorAvailability(Long connectorId) {
        ChargingConnector connector = connectorRepository.findById(connectorId)
                .orElseThrow(() -> new ResourceNotFoundException("Connector not found."));
        return toDto(connector, connector.getAvailability());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ConnectorAvailabilityDto> getStationAvailability(Long stationId) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Charging station not found.");
        }
        return connectorRepository.findByStationIdOrderByIdAsc(stationId).stream()
                .map(c -> toDto(c, c.getAvailability()))
                .toList();
    }

    @Override
    @Transactional
    public ConnectorAvailabilityDto updateConnectorAvailability(Long actorUserId, boolean isAdmin, Long connectorId, AvailabilityUpdateRequest request) {
        ChargingConnector connector = connectorRepository.findById(connectorId)
                .orElseThrow(() -> new ResourceNotFoundException("Connector not found."));
        ChargingStation station = connector.getStation();

        if (!isAdmin) {
            if (station.getOwner() == null || !station.getOwner().getId().equals(actorUserId)) {
                throw new UnauthorizedActionException("You are not authorized to update availability for this station.");
            }
        }

        AvailabilityStatus status;
        try {
            status = AvailabilityStatus.valueOf(request.getStatus().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid availability status. Allowed: AVAILABLE, OCCUPIED, UNAVAILABLE, MAINTENANCE, UNKNOWN");
        }

        int maxUnits = connector.getQuantity() != null ? connector.getQuantity() : 1;
        int units;
        if (status == AvailabilityStatus.AVAILABLE) {
            units = request.getAvailableUnits() != null ? request.getAvailableUnits() : maxUnits;
            if (units < 1 || units > maxUnits) {
                throw new BadRequestException("Available units for AVAILABLE status must be between 1 and " + maxUnits + ".");
            }
        } else {
            units = 0;
        }

        User actor = userRepository.findById(actorUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        ConnectorAvailability av = availabilityRepository.findByConnectorId(connectorId)
                .orElseGet(() -> {
                    ConnectorAvailability created = new ConnectorAvailability();
                    created.setConnector(connector);
                    return created;
                });

        av.setStatus(status);
        av.setAvailableUnits(units);
        av.setDataSource(isAdmin ? AvailabilityDataSource.ADMIN : AvailabilityDataSource.OWNER);
        av.setSimulated(false);
        av.setUpdatedBy(actor);
        av.setLastUpdated(LocalDateTime.now());
        ConnectorAvailability saved = availabilityRepository.save(av);

        station.setLastUpdated(LocalDateTime.now());
        stationRepository.save(station);

        ConnectorAvailabilityDto dto = toDto(connector, saved);
        eventPublisher.publish(dto);
        return dto;
    }

    public static ConnectorAvailabilityDto toDto(ChargingConnector c, ConnectorAvailability av) {
        ConnectorAvailabilityDto dto = new ConnectorAvailabilityDto();
        dto.setStationId(c.getStation().getId());
        dto.setConnectorId(c.getId());
        dto.setConnectorType(c.getConnectorType());
        dto.setTotalUnits(c.getQuantity() != null ? c.getQuantity() : 1);
        if (av != null) {
            dto.setStatus(av.getStatus().name());
            dto.setAvailableUnits(av.getAvailableUnits() != null ? av.getAvailableUnits() : 0);
            dto.setDataSource(av.getDataSource().name());
            dto.setSimulated(av.isSimulated());
            dto.setLastUpdated(av.getLastUpdated());
            dto.setSourceLabel(av.isSimulated() ? "Demo / Simulated Status"
                    : switch (av.getDataSource()) {
                        case OWNER -> "Station Owner Reported";
                        case ADMIN -> "Admin Managed Status";
                        case EXTERNAL_PROVIDER -> "External Provider";
                        case DEMO_SIMULATION -> "Demo / Simulated Status";
                        default -> "Status Unverified";
                    });
        } else {
            dto.setStatus(AvailabilityStatus.UNKNOWN.name());
            dto.setAvailableUnits(0);
            dto.setDataSource(AvailabilityDataSource.SYSTEM.name());
            dto.setSimulated(false);
            dto.setSourceLabel("Status Unverified");
        }
        return dto;
    }
}
