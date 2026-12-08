package com.evmap.service.impl;

import com.evmap.dto.PagedResponse;
import com.evmap.dto.station.StationSearchFilter;
import com.evmap.dto.station.StationSummaryDto;
import com.evmap.entity.ChargingConnector;
import com.evmap.entity.ChargingStation;
import com.evmap.entity.enums.OperationalStatus;
import com.evmap.entity.enums.VerificationStatus;
import com.evmap.mapper.StationMapper;
import com.evmap.repository.ChargingStationRepository;
import com.evmap.service.StationQueryService;
import com.evmap.util.GeoUtils;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class StationQueryServiceImpl implements StationQueryService {

    private static final int MAX_BBOX_RESULTS = 250;
    private final ChargingStationRepository stationRepository;
    private final StationMapper stationMapper;

    public StationQueryServiceImpl(ChargingStationRepository stationRepository, StationMapper stationMapper) {
        this.stationRepository = stationRepository;
        this.stationMapper = stationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StationSummaryDto> searchStations(StationSearchFilter filter) {
        List<ChargingStation> candidates = fetchCandidates(filter);
        List<StationSummaryDto> filtered = filterAndSort(candidates, filter);

        int page = Math.max(filter.getPage(), 0);
        int size = Math.min(Math.max(filter.getSize(), 1), 100);
        int fromIdx = Math.min(page * size, filtered.size());
        int toIdx = Math.min(fromIdx + size, filtered.size());
        return PagedResponse.of(filtered.subList(fromIdx, toIdx), page, size, filtered.size());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StationSummaryDto> findNearby(double lat, double lng, double radiusKm, StationSearchFilter filter) {
        double safeRadius = Math.min(Math.max(radiusKm, 1.0), 250.0);
        StationSearchFilter effective = filter != null ? filter : new StationSearchFilter();
        effective.setUserLat(lat);
        effective.setUserLng(lng);
        effective.setRadiusKm(safeRadius);
        if (effective.getSortBy() == null || effective.getSortBy().isBlank()) {
            effective.setSortBy("distance");
        }

        GeoUtils.BoundingBox box = GeoUtils.boundingBox(lat, lng, safeRadius);
        List<ChargingStation> boxStations = stationRepository.findApprovedWithinBoundingBox(
                box.minLat(), box.maxLat(), box.minLng(), box.maxLng());
        return filterAndSort(boxStations, effective);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StationSummaryDto> findInBoundingBox(double minLat, double maxLat, double minLng, double maxLng,
                                                      Double userLat, Double userLng, StationSearchFilter filter) {
        List<ChargingStation> boxStations = stationRepository.findApprovedWithinBoundingBox(
                BigDecimal.valueOf(Math.min(minLat, maxLat)),
                BigDecimal.valueOf(Math.max(minLat, maxLat)),
                BigDecimal.valueOf(Math.min(minLng, maxLng)),
                BigDecimal.valueOf(Math.max(minLng, maxLng))
        );
        StationSearchFilter effective = filter != null ? filter : new StationSearchFilter();
        effective.setUserLat(userLat);
        effective.setUserLng(userLng);
        List<StationSummaryDto> results = filterAndSort(boxStations, effective);
        if (results.size() > MAX_BBOX_RESULTS) {
            return results.subList(0, MAX_BBOX_RESULTS);
        }
        return results;
    }

    private List<ChargingStation> fetchCandidates(StationSearchFilter filter) {
        if (filter.getUserLat() != null && filter.getUserLng() != null && filter.getRadiusKm() != null) {
            GeoUtils.BoundingBox box = GeoUtils.boundingBox(filter.getUserLat(), filter.getUserLng(), filter.getRadiusKm());
            return stationRepository.findAll(buildSpec(filter, box));
        }
        return stationRepository.findAll(buildSpec(filter, null));
    }

    private Specification<ChargingStation> buildSpec(StationSearchFilter filter, GeoUtils.BoundingBox box) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("verificationStatus"), VerificationStatus.APPROVED));
            predicates.add(cb.notEqual(root.get("operationalStatus"), OperationalStatus.INACTIVE));

            if (box != null) {
                predicates.add(cb.between(root.get("latitude"), box.minLat(), box.maxLat()));
                predicates.add(cb.between(root.get("longitude"), box.minLng(), box.maxLng()));
            }
            if (filter.getCity() != null && !filter.getCity().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("city")), "%" + filter.getCity().trim().toLowerCase() + "%"));
            }
            if (filter.getState() != null && !filter.getState().isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("state")), "%" + filter.getState().trim().toLowerCase() + "%"));
            }
            if (Boolean.TRUE.equals(filter.getReservationOnly())) {
                predicates.add(cb.isTrue(root.get("reservationSupported")));
            }
            if (filter.getQuery() != null && !filter.getQuery().isBlank()) {
                String pattern = "%" + filter.getQuery().trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("stationName")), pattern),
                        cb.like(cb.lower(root.get("city")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("area"), "")), pattern),
                        cb.like(cb.lower(root.get("address")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("postalCode"), "")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("operatorName"), "")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private List<StationSummaryDto> filterAndSort(List<ChargingStation> stations, StationSearchFilter filter) {
        LocalTime now = LocalTime.now();
        List<StationSummaryDto> matched = new ArrayList<>();

        for (ChargingStation s : stations) {
            if (!matchesTextAndLocation(s, filter)) {
                continue;
            }
            if (Boolean.TRUE.equals(filter.getOpenNow()) && !isCurrentlyOpen(s, now)) {
                continue;
            }
            if (Boolean.TRUE.equals(filter.getReservationOnly()) && !s.isReservationSupported()) {
                continue;
            }
            if (!matchesConnectorFilters(s, filter)) {
                continue;
            }

            StationSummaryDto dto = stationMapper.toSummaryDto(s, filter.getUserLat(), filter.getUserLng());

            if (filter.getRadiusKm() != null && dto.getDistanceKm() != null && dto.getDistanceKm() > filter.getRadiusKm()) {
                continue;
            }
            if (Boolean.TRUE.equals(filter.getAvailableOnly())) {
                String st = dto.getAggregateAvailabilityStatus();
                if (!"AVAILABLE".equals(st) && !"LIMITED".equals(st)) {
                    continue;
                }
            }
            matched.add(dto);
        }

        matched.sort(buildComparator(filter.getSortBy()));
        return matched;
    }

    private boolean matchesTextAndLocation(ChargingStation s, StationSearchFilter filter) {
        if (filter.getCity() != null && !filter.getCity().isBlank()) {
            if (s.getCity() == null || !s.getCity().toLowerCase().contains(filter.getCity().trim().toLowerCase())) {
                return false;
            }
        }
        if (filter.getState() != null && !filter.getState().isBlank()) {
            if (s.getState() == null || !s.getState().toLowerCase().contains(filter.getState().trim().toLowerCase())) {
                return false;
            }
        }
        if (filter.getQuery() != null && !filter.getQuery().isBlank()) {
            String q = filter.getQuery().trim().toLowerCase();
            boolean hit = contains(s.getStationName(), q)
                    || contains(s.getCity(), q)
                    || contains(s.getArea(), q)
                    || contains(s.getAddress(), q)
                    || contains(s.getPostalCode(), q)
                    || contains(s.getOperatorName(), q);
            if (!hit) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesConnectorFilters(ChargingStation s, StationSearchFilter filter) {
        boolean hasConnFilter = (filter.getConnectorType() != null && !filter.getConnectorType().isBlank())
                || (filter.getChargingType() != null && !filter.getChargingType().isBlank())
                || (filter.getSpeedTier() != null && !filter.getSpeedTier().isBlank())
                || filter.getMinPowerKw() != null
                || filter.getMaxPowerKw() != null
                || filter.getMaxPricePerKwh() != null;
        if (!hasConnFilter) {
            return true;
        }
        List<ChargingConnector> connectors = s.getConnectors();
        if (connectors == null || connectors.isEmpty()) {
            return false;
        }
        return connectors.stream().anyMatch(c -> {
            if (filter.getConnectorType() != null && !filter.getConnectorType().isBlank()
                    && !c.getConnectorType().equalsIgnoreCase(filter.getConnectorType().trim())) {
                return false;
            }
            if (filter.getChargingType() != null && !filter.getChargingType().isBlank()
                    && !c.getChargingType().name().equalsIgnoreCase(filter.getChargingType().trim())) {
                return false;
            }
            if (filter.getSpeedTier() != null && !filter.getSpeedTier().isBlank()) {
                boolean isFast = c.getPowerKw() != null && c.getPowerKw().compareTo(BigDecimal.valueOf(22)) >= 0;
                if ("FAST".equalsIgnoreCase(filter.getSpeedTier()) && !isFast) return false;
                if ("NORMAL".equalsIgnoreCase(filter.getSpeedTier()) && isFast) return false;
            }
            if (filter.getMinPowerKw() != null
                    && (c.getPowerKw() == null || c.getPowerKw().compareTo(filter.getMinPowerKw()) < 0)) {
                return false;
            }
            if (filter.getMaxPowerKw() != null
                    && (c.getPowerKw() == null || c.getPowerKw().compareTo(filter.getMaxPowerKw()) > 0)) {
                return false;
            }
            if (filter.getMaxPricePerKwh() != null
                    && (c.getPricePerKwh() == null || c.getPricePerKwh().compareTo(filter.getMaxPricePerKwh()) > 0)) {
                return false;
            }
            return true;
        });
    }

    private boolean isCurrentlyOpen(ChargingStation s, LocalTime now) {
        if (s.isOpen24x7()) return true;
        if (s.getOpeningTime() == null || s.getClosingTime() == null) return false;
        if (!s.getClosingTime().isBefore(s.getOpeningTime())) {
            return !now.isBefore(s.getOpeningTime()) && !now.isAfter(s.getClosingTime());
        }
        // Overnight shift
        return !now.isBefore(s.getOpeningTime()) || !now.isAfter(s.getClosingTime());
    }

    private Comparator<StationSummaryDto> buildComparator(String sortBy) {
        String key = sortBy != null ? sortBy.trim().toLowerCase() : "distance";
        return switch (key) {
            case "speed" -> Comparator.comparing(
                    (StationSummaryDto d) -> d.getMaxPowerKw() != null ? d.getMaxPowerKw() : BigDecimal.ZERO,
                    Comparator.reverseOrder()
            );
            case "price" -> Comparator.comparing(
                    d -> d.getMinPricePerKwh() != null ? d.getMinPricePerKwh() : BigDecimal.valueOf(999999)
            );
            case "availability" -> Comparator.comparingInt((StationSummaryDto d) -> switch (d.getAggregateAvailabilityStatus()) {
                case "AVAILABLE" -> 0;
                case "LIMITED" -> 1;
                case "OCCUPIED" -> 2;
                case "UNKNOWN" -> 3;
                default -> 4;
            }).thenComparing(d -> d.getDistanceKm() != null ? d.getDistanceKm() : Double.MAX_VALUE);
            default -> Comparator.comparing(
                    (StationSummaryDto d) -> d.getDistanceKm() != null ? d.getDistanceKm() : Double.MAX_VALUE
            ).thenComparing(StationSummaryDto::getStationName);
        };
    }

    private boolean contains(String source, String needle) {
        return source != null && source.toLowerCase().contains(needle);
    }
}
