package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.booking.BookingCreateRequest;
import com.evmap.dto.booking.BookingDto;
import com.evmap.security.SecurityUtils;
import com.evmap.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
public class BookingApiController {

    private final BookingService bookingService;

    public BookingApiController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<BookingDto>> createBooking(@Valid @RequestBody BookingCreateRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        BookingDto created = bookingService.createBooking(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Charging slot reserved (Demo payment recorded).", created));
    }

    @GetMapping("/my")
    public ResponseEntity<ApiResponse<List<BookingDto>>> myBookings() {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getUserBookings(userId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingDto>> getBooking(@PathVariable Long id) {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getBookingById(userId, SecurityUtils.isAdmin(), id)));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingDto>> cancelBooking(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityUtils.requireCurrentUserId();
        String reason = body != null ? body.get("reason") : null;
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled.",
                bookingService.cancelBooking(userId, SecurityUtils.isAdmin(), id, reason)));
    }

    @GetMapping("/connector/{connectorId}/slots")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> bookedSlots(
            @PathVariable Long connectorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getBookedSlotsForDate(connectorId, date)));
    }
}
