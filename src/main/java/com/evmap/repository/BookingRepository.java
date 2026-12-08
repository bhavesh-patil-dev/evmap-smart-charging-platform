package com.evmap.repository;

import com.evmap.entity.Booking;
import com.evmap.entity.enums.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByStartTimeDesc(Long userId);

    Page<Booking> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    List<Booking> findByStationIdOrderByStartTimeDesc(Long stationId);

    List<Booking> findByStationOwnerIdOrderByStartTimeDesc(Long ownerId);

    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.connector.id = :connectorId
              AND b.bookingStatus IN :activeStatuses
              AND b.startTime < :endTime
              AND b.endTime > :startTime
            """)
    long countOverlappingBookings(
            @Param("connectorId") Long connectorId,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.connector.id = :connectorId
              AND b.bookingStatus IN :activeStatuses
              AND b.startTime >= :dayStart
              AND b.startTime < :dayEnd
            ORDER BY b.startTime ASC
            """)
    List<Booking> findConnectorBookingsInRange(
            @Param("connectorId") Long connectorId,
            @Param("activeStatuses") Collection<BookingStatus> activeStatuses,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd);

    long countByBookingStatus(BookingStatus status);
}
