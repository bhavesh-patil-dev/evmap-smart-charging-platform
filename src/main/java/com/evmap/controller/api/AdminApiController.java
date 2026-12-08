package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.PagedResponse;
import com.evmap.dto.admin.AdminDashboardDto;
import com.evmap.dto.auth.AuthUserResponse;
import com.evmap.dto.booking.BookingDto;
import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.station.StationDetailDto;
import com.evmap.dto.station.StationRejectionRequest;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.dto.sync.SyncLogDto;
import com.evmap.dto.sync.SyncRequest;
import com.evmap.security.SecurityUtils;
import com.evmap.service.AdminService;
import com.evmap.service.StationService;
import com.evmap.service.StationSyncService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final AdminService adminService;
    private final StationService stationService;
    private final StationSyncService syncService;

    public AdminApiController(AdminService adminService,
                              StationService stationService,
                              StationSyncService syncService) {
        this.adminService = adminService;
        this.stationService = stationService;
        this.syncService = syncService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDashboardDto>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboardAnalytics()));
    }

    @GetMapping("/stations/pending")
    public ResponseEntity<ApiResponse<PagedResponse<StationSummaryDto>>> pendingStations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(stationService.getPendingStations(page, size)));
    }

    @GetMapping("/stations")
    public ResponseEntity<ApiResponse<PagedResponse<StationSummaryDto>>> allStations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllStations(page, size)));
    }

    @PutMapping("/stations/{id}/approve")
    public ResponseEntity<ApiResponse<StationDetailDto>> approveStation(@PathVariable Long id) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Station approved.", stationService.approveStation(id, adminId)));
    }

    @PutMapping("/stations/{id}/reject")
    public ResponseEntity<ApiResponse<StationDetailDto>> rejectStation(
            @PathVariable Long id,
            @RequestBody(required = false) StationRejectionRequest request) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        String reason = request != null ? request.getReason() : null;
        return ResponseEntity.ok(ApiResponse.ok("Station rejected.", stationService.rejectStation(id, adminId, reason)));
    }

    @PutMapping("/stations/{id}/operational-status")
    public ResponseEntity<ApiResponse<StationDetailDto>> updateStationOperationalStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        String status = body.getOrDefault("operationalStatus", "ACTIVE");
        return ResponseEntity.ok(ApiResponse.ok("Operational status updated.",
                stationService.updateOperationalStatus(adminId, true, id, status)));
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<PagedResponse<AuthUserResponse>>> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllUsers(page, size)));
    }

    @PutMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AuthUserResponse>> updateUserStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("User status updated.",
                adminService.updateUserStatus(adminId, id, body.getOrDefault("status", "ACTIVE"))));
    }

    @GetMapping("/bookings")
    public ResponseEntity<ApiResponse<PagedResponse<BookingDto>>> bookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllBookings(page, size)));
    }

    @GetMapping("/complaints")
    public ResponseEntity<ApiResponse<PagedResponse<ComplaintRequest.ComplaintDto>>> complaints(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getAllComplaints(page, size)));
    }

    @PutMapping("/complaints/{id}")
    public ResponseEntity<ApiResponse<ComplaintRequest.ComplaintDto>> updateComplaint(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok("Complaint updated.",
                adminService.updateComplaintStatus(adminId, id,
                        body.getOrDefault("status", "RESOLVED"),
                        body.get("adminNotes"))));
    }

    @PostMapping("/sync-stations")
    public ResponseEntity<ApiResponse<SyncLogDto>> syncStations(@RequestBody(required = false) SyncRequest request) {
        Long adminId = SecurityUtils.requireCurrentUserId();
        SyncLogDto result = syncService.syncOpenChargeMap(request, adminId, "MANUAL");
        return ResponseEntity.ok(ApiResponse.ok("Synchronization completed with status: " + result.getStatus(), result));
    }

    @GetMapping("/sync-logs")
    public ResponseEntity<ApiResponse<PagedResponse<SyncLogDto>>> syncLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return ResponseEntity.ok(ApiResponse.ok(syncService.getSyncLogs(page, size)));
    }
}
