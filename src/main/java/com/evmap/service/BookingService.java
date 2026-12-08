package com.evmap.service;

import com.evmap.dto.booking.BookingCreateRequest;
import com.evmap.dto.booking.BookingDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface BookingService {
    BookingDto createBooking(Long userId, BookingCreateRequest request);
    List<BookingDto> getUserBookings(Long userId);
    List<BookingDto> getOwnerBookings(Long ownerId);
    BookingDto getBookingById(Long actorUserId, boolean isAdmin, Long bookingId);
    BookingDto cancelBooking(Long actorUserId, boolean isAdmin, Long bookingId, String reason);
    BookingDto completeBooking(Long actorUserId, boolean isAdmin, Long bookingId);
    List<Map<String, Object>> getBookedSlotsForDate(Long connectorId, LocalDate date);
}
