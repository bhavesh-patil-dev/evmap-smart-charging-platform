package com.evmap.service;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface StationService {

    StationDetailDto createOwnerStation(Long ownerId, StationSaveRequest request);

    StationDetailDto updateOwnerStation(Long actorUserId, boolean isAdmin, Long stationId, StationSaveRequest request);

    ConnectorDto addConnector(Long actorUserId, boolean isAdmin, Long stationId, ConnectorRequest request);

    StationImageDto uploadStationImage(Long actorUserId, boolean isAdmin, Long stationId, MultipartFile file, String caption, boolean primary);

    List<StationSummaryDto> getOwnerStations(Long ownerId);

    StationDetailDto getStationDetail(Long stationId, Long currentUserId, boolean isAdmin, Double userLat, Double userLng);

    List<ConnectorDto> getStationConnectors(Long stationId);

    StationDetailDto approveStation(Long stationId, Long adminId);

    StationDetailDto rejectStation(Long stationId, Long adminId, String reason);

    StationDetailDto updateOperationalStatus(Long actorUserId, boolean isAdmin, Long stationId, String status);

    PagedResponse<StationSummaryDto> getPendingStations(int page, int size);

    PagedResponse<StationSummaryDto> getApprovedStations(int page, int size, Double userLat, Double userLng);

    List<String> getApprovedCities();

    List<String> getApprovedStates();
}
