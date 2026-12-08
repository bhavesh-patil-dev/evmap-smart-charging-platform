package com.evmap.dto.admin;

import com.evmap.dto.sync.SyncLogDto;
import java.util.Map;

public class AdminDashboardDto {
    private long totalUsers;
    private long totalDrivers;
    private long totalOwners;
    private long totalVerifiedStations;
    private long pendingStations;
    private long totalConnectors;
    private long totalBookings;
    private long confirmedBookings;
    private long openComplaints;
    private Map<String, Long> availabilityBreakdown;
    private SyncLogDto latestSyncLog;

    public long getTotalUsers() { return totalUsers; }
    public void setTotalUsers(long totalUsers) { this.totalUsers = totalUsers; }

    public long getTotalDrivers() { return totalDrivers; }
    public void setTotalDrivers(long totalDrivers) { this.totalDrivers = totalDrivers; }

    public long getTotalOwners() { return totalOwners; }
    public void setTotalOwners(long totalOwners) { this.totalOwners = totalOwners; }

    public long getTotalVerifiedStations() { return totalVerifiedStations; }
    public void setTotalVerifiedStations(long totalVerifiedStations) { this.totalVerifiedStations = totalVerifiedStations; }

    public long getPendingStations() { return pendingStations; }
    public void setPendingStations(long pendingStations) { this.pendingStations = pendingStations; }

    public long getTotalConnectors() { return totalConnectors; }
    public void setTotalConnectors(long totalConnectors) { this.totalConnectors = totalConnectors; }

    public long getTotalBookings() { return totalBookings; }
    public void setTotalBookings(long totalBookings) { this.totalBookings = totalBookings; }

    public long getConfirmedBookings() { return confirmedBookings; }
    public void setConfirmedBookings(long confirmedBookings) { this.confirmedBookings = confirmedBookings; }

    public long getOpenComplaints() { return openComplaints; }
    public void setOpenComplaints(long openComplaints) { this.openComplaints = openComplaints; }

    public Map<String, Long> getAvailabilityBreakdown() { return availabilityBreakdown; }
    public void setAvailabilityBreakdown(Map<String, Long> availabilityBreakdown) { this.availabilityBreakdown = availabilityBreakdown; }

    public SyncLogDto getLatestSyncLog() { return latestSyncLog; }
    public void setLatestSyncLog(SyncLogDto latestSyncLog) { this.latestSyncLog = latestSyncLog; }
}
