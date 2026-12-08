package com.evmap.repository;

import com.evmap.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByStationIdOrderByCreatedAtDesc(Long stationId);
    Optional<Review> findByUserIdAndStationId(Long userId, Long stationId);

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.station.id = :stationId")
    Double findAverageRatingByStationId(@Param("stationId") Long stationId);

    long countByStationId(Long stationId);
}
