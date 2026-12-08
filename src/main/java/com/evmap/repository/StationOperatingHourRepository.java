package com.evmap.repository;

import com.evmap.entity.StationOperatingHour;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StationOperatingHourRepository extends JpaRepository<StationOperatingHour, Long> {
    List<StationOperatingHour> findByStationId(Long stationId);
}
