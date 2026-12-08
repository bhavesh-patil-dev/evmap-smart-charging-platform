package com.evmap.repository;

import com.evmap.entity.ChargingConnector;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChargingConnectorRepository extends JpaRepository<ChargingConnector, Long> {
    List<ChargingConnector> findByStationIdOrderByIdAsc(Long stationId);
}
