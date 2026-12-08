package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.booking.BookingDto;
import com.evmap.security.SecurityUtils;
import com.evmap.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/owner/bookings")
public class OwnerBookingApiController {

    private final BookingService bookingService;

    public OwnerBookingApiController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<BookingDto>>> ownerBookings() {
        Long ownerId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getOwnerBookings(ownerId)));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<ApiResponse<BookingDto>> completeBooking(@PathVariable Long id) {
        Long actorId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Booking marked as completed.",
                bookingService.completeBooking(actorId, SecurityUtils.isAdmin(), id)));
    }
}
