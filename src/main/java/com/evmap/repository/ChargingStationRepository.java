package com.evmap.repository;

import com.evmap.entity.ChargingStation;
import com.evmap.entity.enums.OperationalStatus;
import com.evmap.entity.enums.StationSourceType;
import com.evmap.entity.enums.VerificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ChargingStationRepository extends JpaRepository<ChargingStation, Long>, JpaSpecificationExecutor<ChargingStation> {

    Optional<ChargingStation> findBySourceTypeAndExternalStationId(StationSourceType sourceType, String externalStationId);

    Page<ChargingStation> findByVerificationStatus(VerificationStatus status, Pageable pageable);

    List<ChargingStation> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);

    long countByVerificationStatus(VerificationStatus status);

    long countByVerificationStatusAndOperationalStatus(VerificationStatus vStatus, OperationalStatus oStatus);

    @Query("""
            SELECT s FROM ChargingStation s
            WHERE s.verificationStatus = com.evmap.entity.enums.VerificationStatus.APPROVED
              AND s.operationalStatus <> com.evmap.entity.enums.OperationalStatus.INACTIVE
              AND s.latitude BETWEEN :minLat AND :maxLat
              AND s.longitude BETWEEN :minLng AND :maxLng
            """)
    List<ChargingStation> findApprovedWithinBoundingBox(
            @Param("minLat") BigDecimal minLat,
            @Param("maxLat") BigDecimal maxLat,
            @Param("minLng") BigDecimal minLng,
            @Param("maxLng") BigDecimal maxLng);

    @Query("""
            SELECT DISTINCT s.city FROM ChargingStation s
            WHERE s.verificationStatus = com.evmap.entity.enums.VerificationStatus.APPROVED
            ORDER BY s.city ASC
            """)
    List<String> findDistinctApprovedCities();

    @Query("""
            SELECT DISTINCT s.state FROM ChargingStation s
            WHERE s.verificationStatus = com.evmap.entity.enums.VerificationStatus.APPROVED
            ORDER BY s.state ASC
            """)
    List<String> findDistinctApprovedStates();
}
