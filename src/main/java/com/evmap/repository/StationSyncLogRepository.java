package com.evmap.repository;

import com.evmap.entity.StationSyncLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface StationSyncLogRepository extends JpaRepository<StationSyncLog, Long> {
    Page<StationSyncLog> findAllByOrderByStartedAtDesc(Pageable pageable);
    Optional<StationSyncLog> findTopByOrderByStartedAtDesc();
}
