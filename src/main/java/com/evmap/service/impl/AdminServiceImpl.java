package com.evmap.service.impl;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.admin.AdminDashboardDto;
import com.evmap.dto.auth.AuthUserResponse;
import com.evmap.dto.booking.BookingDto;
import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.entity.Booking;
import com.evmap.entity.Complaint;
import com.evmap.entity.User;
import com.evmap.entity.enums.*;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.mapper.StationMapper;
import com.evmap.repository.*;
import com.evmap.service.AdminService;
import com.evmap.service.StationSyncService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final ChargingStationRepository stationRepository;
    private final ChargingConnectorRepository connectorRepository;
    private final ConnectorAvailabilityRepository availabilityRepository;
    private final BookingRepository bookingRepository;
    private final BookingTransactionRepository transactionRepository;
    private final ComplaintRepository complaintRepository;
    private final StationSyncService syncService;
    private final StationMapper stationMapper;

    public AdminServiceImpl(UserRepository userRepository,
                            ChargingStationRepository stationRepository,
                            ChargingConnectorRepository connectorRepository,
                            ConnectorAvailabilityRepository availabilityRepository,
                            BookingRepository bookingRepository,
                            BookingTransactionRepository transactionRepository,
                            ComplaintRepository complaintRepository,
                            StationSyncService syncService,
                            StationMapper stationMapper) {
        this.userRepository = userRepository;
        this.stationRepository = stationRepository;
        this.connectorRepository = connectorRepository;
        this.availabilityRepository = availabilityRepository;
        this.bookingRepository = bookingRepository;
        this.transactionRepository = transactionRepository;
        this.complaintRepository = complaintRepository;
        this.syncService = syncService;
        this.stationMapper = stationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboardAnalytics() {
        AdminDashboardDto dto = new AdminDashboardDto();
        dto.setTotalUsers(userRepository.count());
        dto.setTotalDrivers(userRepository.countByRoleName(RoleName.USER));
        dto.setTotalOwners(userRepository.countByRoleName(RoleName.OWNER));
        dto.setTotalVerifiedStations(stationRepository.countByVerificationStatus(VerificationStatus.APPROVED));
        dto.setPendingStations(stationRepository.countByVerificationStatus(VerificationStatus.PENDING));
        dto.setTotalConnectors(connectorRepository.count());
        dto.setTotalBookings(bookingRepository.count());
        dto.setConfirmedBookings(bookingRepository.countByBookingStatus(BookingStatus.CONFIRMED));
        dto.setOpenComplaints(complaintRepository.countByStatus(ComplaintStatus.OPEN));

        Map<String, Long> breakdown = new LinkedHashMap<>();
        for (AvailabilityStatus st : AvailabilityStatus.values()) {
            breakdown.put(st.name(), availabilityRepository.countByStatus(st));
        }
        dto.setAvailabilityBreakdown(breakdown);
        dto.setLatestSyncLog(syncService.getLatestSyncLog());
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<AuthUserResponse> getAllUsers(int page, int size) {
        Page<User> users = userRepository.findAll(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.from(users.map(AuthServiceImpl::toResponse));
    }

    @Override
    @Transactional
    public AuthUserResponse updateUserStatus(Long adminId, Long userId, String status) {
        if (adminId.equals(userId)) {
            throw new BadRequestException("You cannot suspend your own administrator account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        UserStatus targetStatus;
        try {
            targetStatus = UserStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid user status. Allowed: ACTIVE, SUSPENDED");
        }
        user.setStatus(targetStatus);
        return AuthServiceImpl.toResponse(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StationSummaryDto> getAllStations(int page, int size) {
        return PagedResponse.from(stationRepository.findAll(
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt")))
                .map(s -> stationMapper.toSummaryDto(s, null, null)));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<BookingDto> getAllBookings(int page, int size) {
        Page<Booking> p = bookingRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PagedResponse.from(p.map(b -> BookingServiceImpl.toDto(b, transactionRepository.findByBookingId(b.getId()).orElse(null))));
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ComplaintRequest.ComplaintDto> getAllComplaints(int page, int size) {
        Page<Complaint> p = complaintRepository.findAllByOrderByCreatedAtDesc(
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
        return PagedResponse.from(p.map(this::toComplaintDto));
    }

    @Override
    @Transactional
    public ComplaintRequest.ComplaintDto updateComplaintStatus(Long adminId, Long complaintId, String status, String adminNotes) {
        Complaint c = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found."));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found."));
        ComplaintStatus targetStatus;
        try {
            targetStatus = ComplaintStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid complaint status.");
        }
        c.setStatus(targetStatus);
        if (adminNotes != null) {
            c.setAdminNotes(adminNotes.trim());
        }
        if (targetStatus == ComplaintStatus.RESOLVED || targetStatus == ComplaintStatus.DISMISSED) {
            c.setResolvedBy(admin);
            c.setResolvedAt(LocalDateTime.now());
        }
        return toComplaintDto(complaintRepository.save(c));
    }

    private ComplaintRequest.ComplaintDto toComplaintDto(Complaint c) {
        ComplaintRequest.ComplaintDto dto = new ComplaintRequest.ComplaintDto();
        dto.setId(c.getId());
        dto.setUserId(c.getUser().getId());
        dto.setUserName(c.getUser().getFullName());
        dto.setStationId(c.getStation().getId());
        dto.setStationName(c.getStation().getStationName());
        dto.setComplaintType(c.getComplaintType());
        dto.setDescription(c.getDescription());
        dto.setStatus(c.getStatus().name());
        dto.setAdminNotes(c.getAdminNotes());
        dto.setCreatedAt(c.getCreatedAt());
        dto.setResolvedAt(c.getResolvedAt());
        return dto;
    }
}
