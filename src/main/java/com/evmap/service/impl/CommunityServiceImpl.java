package com.evmap.service.impl;

import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.community.ReviewRequest;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.entity.*;
import com.evmap.entity.enums.ComplaintStatus;
import com.evmap.entity.enums.VerificationStatus;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.mapper.StationMapper;
import com.evmap.repository.*;
import com.evmap.service.CommunityService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CommunityServiceImpl implements CommunityService {

    private final FavouriteStationRepository favouriteRepository;
    private final ReviewRepository reviewRepository;
    private final ComplaintRepository complaintRepository;
    private final ChargingStationRepository stationRepository;
    private final UserRepository userRepository;
    private final StationMapper stationMapper;

    public CommunityServiceImpl(FavouriteStationRepository favouriteRepository,
                                ReviewRepository reviewRepository,
                                ComplaintRepository complaintRepository,
                                ChargingStationRepository stationRepository,
                                UserRepository userRepository,
                                StationMapper stationMapper) {
        this.favouriteRepository = favouriteRepository;
        this.reviewRepository = reviewRepository;
        this.complaintRepository = complaintRepository;
        this.stationRepository = stationRepository;
        this.userRepository = userRepository;
        this.stationMapper = stationMapper;
    }

    @Override
    @Transactional
    public void addFavourite(Long userId, Long stationId) {
        if (favouriteRepository.existsByUserIdAndStationId(userId, stationId)) {
            return;
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));

        FavouriteStation fav = new FavouriteStation();
        fav.setUser(user);
        fav.setStation(station);
        favouriteRepository.save(fav);
    }

    @Override
    @Transactional
    public void removeFavourite(Long userId, Long stationId) {
        favouriteRepository.deleteByUserIdAndStationId(userId, stationId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StationSummaryDto> getUserFavourites(Long userId) {
        return favouriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(f -> stationMapper.toSummaryDto(f.getStation(), null, null))
                .toList();
    }

    @Override
    @Transactional
    public ReviewRequest.ReviewDto submitReview(Long userId, Long stationId, ReviewRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        ChargingStation station = stationRepository.findById(stationId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));
        if (station.getVerificationStatus() != VerificationStatus.APPROVED) {
            throw new BadRequestException("Only approved stations can be reviewed.");
        }

        Review review = reviewRepository.findByUserIdAndStationId(userId, stationId)
                .orElseGet(() -> {
                    Review r = new Review();
                    r.setUser(user);
                    r.setStation(station);
                    return r;
                });
        review.setRating(request.getRating());
        review.setReviewText(request.getReviewText() != null ? request.getReviewText().trim() : null);
        Review saved = reviewRepository.save(review);
        return toReviewDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReviewRequest.ReviewDto> getStationReviews(Long stationId) {
        if (!stationRepository.existsById(stationId)) {
            throw new ResourceNotFoundException("Charging station not found.");
        }
        return reviewRepository.findByStationIdOrderByCreatedAtDesc(stationId).stream()
                .map(this::toReviewDto)
                .toList();
    }

    @Override
    @Transactional
    public ComplaintRequest.ComplaintDto submitComplaint(Long userId, ComplaintRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        ChargingStation station = stationRepository.findById(request.getStationId())
                .orElseThrow(() -> new ResourceNotFoundException("Charging station not found."));

        Complaint c = new Complaint();
        c.setUser(user);
        c.setStation(station);
        c.setComplaintType(request.getComplaintType().trim());
        c.setDescription(request.getDescription().trim());
        c.setStatus(ComplaintStatus.OPEN);
        return toComplaintDto(complaintRepository.save(c));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ComplaintRequest.ComplaintDto> getUserComplaints(Long userId) {
        return complaintRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::toComplaintDto)
                .toList();
    }

    private ReviewRequest.ReviewDto toReviewDto(Review r) {
        ReviewRequest.ReviewDto dto = new ReviewRequest.ReviewDto();
        dto.setId(r.getId());
        dto.setUserId(r.getUser().getId());
        dto.setUserName(r.getUser().getFullName());
        dto.setStationId(r.getStation().getId());
        dto.setRating(r.getRating());
        dto.setReviewText(r.getReviewText());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    public ComplaintRequest.ComplaintDto toComplaintDto(Complaint c) {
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
