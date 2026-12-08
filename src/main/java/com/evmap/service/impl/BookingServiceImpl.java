package com.evmap.service.impl;

import com.evmap.dto.booking.BookingCreateRequest;
import com.evmap.dto.booking.BookingDto;
import com.evmap.entity.*;
import com.evmap.entity.enums.*;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ConflictException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.exception.UnauthorizedActionException;
import com.evmap.repository.*;
import com.evmap.service.BookingService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingServiceImpl implements BookingService {

    private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;
    private final BookingTransactionRepository transactionRepository;
    private final ChargingStationRepository stationRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final UserRepository userRepository;

    public BookingServiceImpl(BookingRepository bookingRepository,
                              BookingTransactionRepository transactionRepository,
                              ChargingStationRepository stationRepository,
                              ChargingConnectorRepository connectorRepository,
                              UserRepository userRepository) {
        this.bookingRepository = bookingRepository;
        this.transactionRepository = transactionRepository;
        this.stationRepository = stationRepository;
        this.connectorRepository = connectorRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public BookingDto createBooking(Long userId, BookingCreateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User account not found."));

        ChargingStation station = stationRepository.findById(request.getStationId())
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));

        if (station.getVerificationStatus() != VerificationStatus.APPROVED
                || station.getOperationalStatus() != OperationalStatus.ACTIVE) {
            throw new BadRequestException("This charging station is currently unavailable for reservations.");
        }
        if (!station.isReservationSupported()) {
            throw new BadRequestException("This station does not support advance slot reservations.");
        }

        ChargingConnector connector = connectorRepository.findById(request.getConnectorId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected connector not found."));
        if (!connector.getStation().getId().equals(station.getId())) {
            throw new BadRequestException("Selected connector does not belong to the chosen station.");
        }
        if (!connector.isReservationSupported()) {
            throw new BadRequestException("Reservations are not enabled for this connector.");
        }

        LocalDateTime start = request.getStartTime();
        LocalDateTime now = LocalDateTime.now();
        if (start.isBefore(now.minusMinutes(1))) {
            throw new BadRequestException("Cannot book a charging slot in the past.");
        }
        LocalDateTime end = start.plusMinutes(request.getDurationMinutes());

        // Validate connector operational availability
        ConnectorAvailability av = connector.getAvailability();
        if (av != null && (av.getStatus() == AvailabilityStatus.UNAVAILABLE || av.getStatus() == AvailabilityStatus.MAINTENANCE)) {
            throw new ConflictException("Selected connector is currently under maintenance or unavailable.");
        }

        int capacity = connector.getQuantity() != null ? Math.max(1, connector.getQuantity()) : 1;
        long overlapping = bookingRepository.countOverlappingBookings(
                connector.getId(), ACTIVE_BOOKING_STATUSES, start, end);
        if (overlapping >= capacity) {
            throw new ConflictException("No free charging units remain on this connector for the selected time slot. Please choose another time.");
        }

        // Estimate energy cost (conservatively 50% average charge rate * price/kWh, or flat ₹50 demo slot fee if unpriced)
        BigDecimal estAmount = calculateDemoEstimate(connector, request.getDurationMinutes());

        Booking booking = new Booking();
        booking.setBookingReference("EVM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        booking.setUser(user);
        booking.setStation(station);
        booking.setConnector(connector);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setDurationMinutes(request.getDurationMinutes());
        booking.setEstimatedAmount(estAmount);
        booking.setBookingStatus(BookingStatus.CONFIRMED);
        booking.setNotes(request.getNotes() != null ? request.getNotes().trim() : null);

        Booking saved = bookingRepository.save(booking);

        // Clearly labelled Demo Payment workflow (no real payment processed)
        BookingTransaction tx = new BookingTransaction();
        tx.setBooking(saved);
        tx.setTransactionRef("DEMO-TX-" + UUID.randomUUID().toString().substring(0, 10).toUpperCase());
        tx.setAmount(estAmount);
        tx.setCurrency("INR");
        tx.setPaymentMethod(request.getPaymentMethod() != null ? request.getPaymentMethod().trim() : "DEMO_UPI");
        tx.setPaymentStatus("DEMO_PAID");
        tx.setDemoPayment(true);
        tx.setPaidAt(LocalDateTime.now());
        transactionRepository.save(tx);

        return toDto(saved, tx);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingDto> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByStartTimeDesc(userId).stream()
                .map(b -> toDto(b, transactionRepository.findByBookingId(b.getId()).orElse(null)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingDto> getOwnerBookings(Long ownerId) {
        return bookingRepository.findByStationOwnerIdOrderByStartTimeDesc(ownerId).stream()
                .map(b -> toDto(b, transactionRepository.findByBookingId(b.getId()).orElse(null)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BookingDto getBookingById(Long actorUserId, boolean isAdmin, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        boolean isOwner = booking.getStation().getOwner() != null
                && booking.getStation().getOwner().getId().equals(actorUserId);
        if (!isAdmin && !isOwner && !booking.getUser().getId().equals(actorUserId)) {
            throw new UnauthorizedActionException("You are not authorized to view this booking.");
        }
        return toDto(booking, transactionRepository.findByBookingId(bookingId).orElse(null));
    }

    @Override
    @Transactional
    public BookingDto cancelBooking(Long actorUserId, boolean isAdmin, Long bookingId, String reason) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));

        boolean isStationOwner = booking.getStation().getOwner() != null
                && booking.getStation().getOwner().getId().equals(actorUserId);
        if (!isAdmin && !isStationOwner && !booking.getUser().getId().equals(actorUserId)) {
            throw new UnauthorizedActionException("You are not authorized to cancel this booking.");
        }

        if (booking.getBookingStatus() == BookingStatus.CANCELLED) {
            throw new BadRequestException("This booking has already been cancelled.");
        }
        if (booking.getBookingStatus() == BookingStatus.COMPLETED) {
            throw new BadRequestException("Completed bookings cannot be cancelled.");
        }
        if (booking.getEndTime().isBefore(LocalDateTime.now())) {
            throw new BadRequestException("Past bookings cannot be cancelled.");
        }

        booking.setBookingStatus(BookingStatus.CANCELLED);
        booking.setCancelledAt(LocalDateTime.now());
        booking.setCancellationReason(reason != null && !reason.isBlank() ? reason.trim() : "Cancelled by user");
        Booking saved = bookingRepository.save(booking);
        return toDto(saved, transactionRepository.findByBookingId(bookingId).orElse(null));
    }

    @Override
    @Transactional
    public BookingDto completeBooking(Long actorUserId, boolean isAdmin, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        boolean isStationOwner = booking.getStation().getOwner() != null
                && booking.getStation().getOwner().getId().equals(actorUserId);
        if (!isAdmin && !isStationOwner) {
            throw new UnauthorizedActionException("Only the station owner or admin can mark a booking completed.");
        }
        if (booking.getBookingStatus() != BookingStatus.CONFIRMED) {
            throw new BadRequestException("Only confirmed bookings can be marked as completed.");
        }
        booking.setBookingStatus(BookingStatus.COMPLETED);
        return toDto(bookingRepository.save(booking), transactionRepository.findByBookingId(bookingId).orElse(null));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Map<String, Object>> getBookedSlotsForDate(Long connectorId, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = dayStart.plusDays(1);
        return bookingRepository.findConnectorBookingsInRange(connectorId, ACTIVE_BOOKING_STATUSES, dayStart, dayEnd)
                .stream()
                .map(b -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("startTime", b.getStartTime());
                    m.put("endTime", b.getEndTime());
                    m.put("status", b.getBookingStatus().name());
                    return m;
                })
                .toList();
    }

    private BigDecimal calculateDemoEstimate(ChargingConnector c, int durationMinutes) {
        if (c.getPricePerKwh() == null || c.getPowerKw() == null) {
            return BigDecimal.valueOf(50.00).setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal hours = BigDecimal.valueOf(durationMinutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
        // Conservative 60% average charge curve estimate
        BigDecimal estimatedKwh = c.getPowerKw().multiply(hours).multiply(BigDecimal.valueOf(0.60));
        return estimatedKwh.multiply(c.getPricePerKwh()).setScale(2, RoundingMode.HALF_UP);
    }

    public static BookingDto toDto(Booking b, BookingTransaction tx) {
        BookingDto dto = new BookingDto();
        dto.setId(b.getId());
        dto.setBookingReference(b.getBookingReference());
        dto.setUserId(b.getUser().getId());
        dto.setUserName(b.getUser().getFullName());
        dto.setUserEmail(b.getUser().getEmail());
        dto.setStationId(b.getStation().getId());
        dto.setStationName(b.getStation().getStationName());
        dto.setStationCity(b.getStation().getCity());
        dto.setConnectorId(b.getConnector().getId());
        dto.setConnectorType(b.getConnector().getConnectorType());
        dto.setChargingType(b.getConnector().getChargingType().name());
        dto.setPowerKw(b.getConnector().getPowerKw());
        dto.setStartTime(b.getStartTime());
        dto.setEndTime(b.getEndTime());
        dto.setDurationMinutes(b.getDurationMinutes());
        dto.setEstimatedAmount(b.getEstimatedAmount());
        dto.setBookingStatus(b.getBookingStatus().name());
        dto.setNotes(b.getNotes());
        dto.setCancellationReason(b.getCancellationReason());
        dto.setCreatedAt(b.getCreatedAt());
        if (tx != null) {
            dto.setPaymentStatus(tx.getPaymentStatus());
            dto.setDemoPayment(tx.isDemoPayment());
            dto.setTransactionRef(tx.getTransactionRef());
        }
        return dto;
    }
}
