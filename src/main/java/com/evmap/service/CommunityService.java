package com.evmap.service;

import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.community.ReviewRequest;
import com.evmap.dto.station.StationSummaryDto;

import java.util.List;

public interface CommunityService {
    void addFavourite(Long userId, Long stationId);
    void removeFavourite(Long userId, Long stationId);
    List<StationSummaryDto> getUserFavourites(Long userId);

    ReviewRequest.ReviewDto submitReview(Long userId, Long stationId, ReviewRequest request);
    List<ReviewRequest.ReviewDto> getStationReviews(Long stationId);

    ComplaintRequest.ComplaintDto submitComplaint(Long userId, ComplaintRequest request);
    List<ComplaintRequest.ComplaintDto> getUserComplaints(Long userId);
}
