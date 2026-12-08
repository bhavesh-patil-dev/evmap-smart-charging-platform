package com.evmap.service;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.admin.AdminDashboardDto;
import com.evmap.dto.auth.AuthUserResponse;
import com.evmap.dto.booking.BookingDto;
import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.station.StationSummaryDto;

public interface AdminService {
    AdminDashboardDto getDashboardAnalytics();
    PagedResponse<AuthUserResponse> getAllUsers(int page, int size);
    AuthUserResponse updateUserStatus(Long adminId, Long userId, String status);
    PagedResponse<StationSummaryDto> getAllStations(int page, int size);
    PagedResponse<BookingDto> getAllBookings(int page, int size);
    PagedResponse<ComplaintRequest.ComplaintDto> getAllComplaints(int page, int size);
    ComplaintRequest.ComplaintDto updateComplaintStatus(Long adminId, Long complaintId, String status, String adminNotes);
}
