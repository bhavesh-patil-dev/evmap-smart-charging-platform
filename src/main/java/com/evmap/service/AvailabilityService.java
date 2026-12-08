package com.evmap.service;

import com.evmap.dto.availability.AvailabilityUpdateRequest;
import com.evmap.dto.availability.ConnectorAvailabilityDto;

import java.util.List;

public interface AvailabilityService {
    ConnectorAvailabilityDto getConnectorAvailability(Long connectorId);
    List<ConnectorAvailabilityDto> getStationAvailability(Long stationId);
    ConnectorAvailabilityDto updateConnectorAvailability(Long actorUserId, boolean isAdmin, Long connectorId, AvailabilityUpdateRequest request);
}
