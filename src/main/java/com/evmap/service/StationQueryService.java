package com.evmap.service;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.StationSearchFilter;
import com.evmap.dto.station.StationSummaryDto;

import java.util.List;

public interface StationQueryService {
    PagedResponse<StationSummaryDto> searchStations(StationSearchFilter filter);
    List<StationSummaryDto> findNearby(double lat, double lng, double radiusKm, StationSearchFilter filter);
    List<StationSummaryDto> findInBoundingBox(double minLat, double maxLat, double minLng, double maxLng, Double userLat, Double userLng, StationSearchFilter filter);
}
