package com.evmap.controller.api;

import com.evmap.dto.ApiResponse;
import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.community.ReviewRequest;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.security.SecurityUtils;
import com.evmap.service.CommunityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CommunityApiController {

    private final CommunityService communityService;

    public CommunityApiController(CommunityService communityService) {
        this.communityService = communityService;
    }

    @GetMapping("/favourites")
    public ResponseEntity<ApiResponse<List<StationSummaryDto>>> listFavourites() {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(communityService.getUserFavourites(userId)));
    }

    @PostMapping("/favourites/{stationId}")
    public ResponseEntity<ApiResponse<Void>> addFavourite(@PathVariable Long stationId) {
        Long userId = SecurityUtils.requireCurrentUserId();
        communityService.addFavourite(userId, stationId);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Added to favourites.", null));
    }

    @DeleteMapping("/favourites/{stationId}")
    public ResponseEntity<ApiResponse<Void>> removeFavourite(@PathVariable Long stationId) {
        Long userId = SecurityUtils.requireCurrentUserId();
        communityService.removeFavourite(userId, stationId);
        return ResponseEntity.ok(ApiResponse.ok("Removed from favourites.", null));
    }

    @GetMapping("/stations/{stationId}/reviews")
    public ResponseEntity<ApiResponse<List<ReviewRequest.ReviewDto>>> listReviews(@PathVariable Long stationId) {
        return ResponseEntity.ok(ApiResponse.ok(communityService.getStationReviews(stationId)));
    }

    @PostMapping("/stations/{stationId}/reviews")
    public ResponseEntity<ApiResponse<ReviewRequest.ReviewDto>> submitReview(
            @PathVariable Long stationId,
            @Valid @RequestBody ReviewRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Review submitted.", communityService.submitReview(userId, stationId, request)));
    }

    @PostMapping("/complaints")
    public ResponseEntity<ApiResponse<ComplaintRequest.ComplaintDto>> submitComplaint(
            @Valid @RequestBody ComplaintRequest request) {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report submitted. Our team will review it shortly.",
                        communityService.submitComplaint(userId, request)));
    }

    @GetMapping("/complaints/my")
    public ResponseEntity<ApiResponse<List<ComplaintRequest.ComplaintDto>>> myComplaints() {
        Long userId = SecurityUtils.requireCurrentUserId();
        return ResponseEntity.ok(ApiResponse.ok(communityService.getUserComplaints(userId)));
    }
}
