package com.evmap.repository;

import com.evmap.entity.FavouriteStation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface FavouriteStationRepository extends JpaRepository<FavouriteStation, Long> {
    List<FavouriteStation> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<FavouriteStation> findByUserIdAndStationId(Long userId, Long stationId);
    boolean existsByUserIdAndStationId(Long userId, Long stationId);
    void deleteByUserIdAndStationId(Long userId, Long stationId);
}
