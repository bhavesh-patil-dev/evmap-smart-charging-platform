package com.evmap.repository;

import com.evmap.entity.StationImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface StationImageRepository extends JpaRepository<StationImage, Long> {
    List<StationImage> findByStationIdOrderByPrimaryDescCreatedAtAsc(Long stationId);
}
