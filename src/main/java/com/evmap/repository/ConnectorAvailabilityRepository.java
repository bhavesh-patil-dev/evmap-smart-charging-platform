package com.evmap.repository;

import com.evmap.entity.ConnectorAvailability;
import com.evmap.entity.enums.AvailabilityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ConnectorAvailabilityRepository extends JpaRepository<ConnectorAvailability, Long> {
    Optional<ConnectorAvailability> findByConnectorId(Long connectorId);
    List<ConnectorAvailability> findByConnectorStationId(Long stationId);
    List<ConnectorAvailability> findBySimulatedTrue();
    long countByStatus(AvailabilityStatus status);
}
