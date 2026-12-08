package com.evmap.controller.web;

import com.evmap.dto.station.StationDetailDto;
import com.evmap.security.SecurityUtils;
import com.evmap.service.AuthService;
import com.evmap.service.BookingService;
import com.evmap.service.CommunityService;
import com.evmap.service.StationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class DashboardPageController {

    private final StationService stationService;
    private final AuthService authService;
    private final BookingService bookingService;
    private final CommunityService communityService;

    public DashboardPageController(StationService stationService,
                                   AuthService authService,
                                   BookingService bookingService,
                                   CommunityService communityService) {
        this.stationService = stationService;
        this.authService = authService;
        this.bookingService = bookingService;
        this.communityService = communityService;
    }

    @GetMapping("/booking/{stationId}")
    public String bookingPage(@PathVariable Long stationId, Model model) {
        Long userId = SecurityUtils.requireCurrentUserId();
        StationDetailDto station = stationService.getStationDetail(stationId, userId, SecurityUtils.isAdmin(), null, null);
        model.addAttribute("station", station);
        return "booking";
    }

    @GetMapping("/my-bookings")
    public String myBookingsPage(Model model) {
        Long userId = SecurityUtils.requireCurrentUserId();
        model.addAttribute("bookings", bookingService.getUserBookings(userId));
        return "my-bookings";
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        Long userId = SecurityUtils.requireCurrentUserId();
        model.addAttribute("user", authService.getCurrentUser(userId));
        model.addAttribute("favourites", communityService.getUserFavourites(userId));
        model.addAttribute("recentBookings", bookingService.getUserBookings(userId));
        model.addAttribute("complaints", communityService.getUserComplaints(userId));
        return "profile";
    }

    @GetMapping("/owner/dashboard")
    public String ownerDashboard() {
        return "owner/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard() {
        return "admin/dashboard";
    }
}
