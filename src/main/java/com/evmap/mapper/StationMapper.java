package com.evmap.mapper;

import com.evmap.dto.station.*;
import com.evmap.entity.*;
import com.evmap.entity.enums.AvailabilityDataSource;
import com.evmap.entity.enums.AvailabilityStatus;
import com.evmap.entity.enums.OperationalStatus;
import com.evmap.repository.ReviewRepository;
import com.evmap.util.GeoUtils;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
public class StationMapper {

    private final ReviewRepository reviewRepository;

    public StationMapper(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    public StationSummaryDto toSummaryDto(ChargingStation station, Double userLat, Double userLng) {
        StationSummaryDto dto = new StationSummaryDto();
        populateSummaryFields(dto, station, userLat, userLng);
        return dto;
    }

    public StationDetailDto toDetailDto(ChargingStation station, Double userLat, Double userLng, boolean isFavourite) {
        StationDetailDto dto = new StationDetailDto();
        populateSummaryFields(dto, station, userLat, userLng);
        dto.setDescription(station.getDescription());
        dto.setContactPhone(station.getContactPhone());
        dto.setContactEmail(station.getContactEmail());
        dto.setRejectionReason(station.getRejectionReason());
        dto.setExternalStationId(station.getExternalStationId());
        if (station.getExternalSource() != null) {
            dto.setExternalAttribution(station.getExternalSource().getAttributionText());
        }
        if (station.getOwner() != null) {
            dto.setOwnerId(station.getOwner().getId());
            dto.setOwnerName(station.getOwner().getFullName());
        }
        dto.setFavourite(isFavourite);

        List<ConnectorDto> connectorDtos = new ArrayList<>();
        if (station.getConnectors() != null) {
            for (ChargingConnector c : station.getConnectors()) {
                connectorDtos.add(toConnectorDto(c));
            }
        }
        dto.setConnectors(connectorDtos);

        List<StationImageDto> imageDtos = new ArrayList<>();
        if (station.getImages() != null) {
            for (StationImage img : station.getImages()) {
                StationImageDto imgDto = new StationImageDto();
                imgDto.setId(img.getId());
                imgDto.setImageUrl(img.getImageUrl());
                imgDto.setCaption(img.getCaption());
                imgDto.setPrimary(img.isPrimary());
                imageDtos.add(imgDto);
            }
        }
        dto.setImages(imageDtos);
        return dto;
    }

    public ConnectorDto toConnectorDto(ChargingConnector c) {
        ConnectorDto dto = new ConnectorDto();
        dto.setId(c.getId());
        dto.setConnectorType(c.getConnectorType());
        dto.setChargingType(c.getChargingType().name());
        dto.setPowerKw(c.getPowerKw());
        dto.setQuantity(c.getQuantity());
        dto.setPricePerKwh(c.getPricePerKwh());
        dto.setReservationSupported(c.isReservationSupported());

        ConnectorAvailability av = c.getAvailability();
        if (av != null) {
            dto.setAvailabilityStatus(av.getStatus().name());
            dto.setAvailableUnits(av.getAvailableUnits());
            dto.setDataSource(av.getDataSource().name());
            dto.setSimulated(av.isSimulated());
            dto.setLastUpdated(av.getLastUpdated());
        } else {
            dto.setAvailabilityStatus(AvailabilityStatus.UNKNOWN.name());
            dto.setAvailableUnits(0);
            dto.setDataSource(AvailabilityDataSource.SYSTEM.name());
            dto.setSimulated(false);
        }
        return dto;
    }

    private void populateSummaryFields(StationSummaryDto dto, ChargingStation station, Double userLat, Double userLng) {
        dto.setId(station.getId());
        dto.setStationName(station.getStationName());
        dto.setOperatorName(station.getOperatorName());
        dto.setAddress(station.getAddress());
        dto.setArea(station.getArea());
        dto.setCity(station.getCity());
        dto.setState(station.getState());
        dto.setPostalCode(station.getPostalCode());
        dto.setCountry(station.getCountry());
        dto.setLatitude(station.getLatitude());
        dto.setLongitude(station.getLongitude());
        dto.setOpeningTime(station.getOpeningTime());
        dto.setClosingTime(station.getClosingTime());
        dto.setOpen24x7(station.isOpen24x7());
        dto.setOperationalStatus(station.getOperationalStatus().name());
        dto.setVerificationStatus(station.getVerificationStatus().name());
        dto.setReservationSupported(station.isReservationSupported());
        dto.setSourceType(station.getSourceType().name());
        dto.setDemo(station.isDemo());
        dto.setLastUpdated(station.getLastUpdated());

        if (userLat != null && userLng != null) {
            dto.setDistanceKm(GeoUtils.haversineKm(userLat, userLng, station.getLatitude(), station.getLongitude()));
        }

        int totalChargers = 0;
        int availableChargers = 0;
        boolean anyOccupied = false;
        boolean anyAvailable = false;
        boolean anyUnavailableOrMaint = false;
        boolean anyKnownStatus = false;
        boolean anySimulated = station.isDemo();
        AvailabilityDataSource primaryDataSource = null;

        BigDecimal maxPower = null;
        BigDecimal minPrice = null;
        Set<String> connTypes = new LinkedHashSet<>();
        Set<String> chargeTypes = new LinkedHashSet<>();

        List<ChargingConnector> connectors = station.getConnectors() != null ? station.getConnectors() : List.of();
        for (ChargingConnector c : connectors) {
            int qty = c.getQuantity() != null ? c.getQuantity() : 1;
            totalChargers += qty;
            connTypes.add(c.getConnectorType());
            chargeTypes.add(c.getChargingType().name());

            if (c.getPowerKw() != null && (maxPower == null || c.getPowerKw().compareTo(maxPower) > 0)) {
                maxPower = c.getPowerKw();
            }
            if (c.getPricePerKwh() != null && (minPrice == null || c.getPricePerKwh().compareTo(minPrice) < 0)) {
                minPrice = c.getPricePerKwh();
            }

            ConnectorAvailability av = c.getAvailability();
            if (av != null) {
                if (av.isSimulated()) {
                    anySimulated = true;
                }
                if (primaryDataSource == null) {
                    primaryDataSource = av.getDataSource();
                }
                AvailabilityStatus st = av.getStatus();
                if (st != AvailabilityStatus.UNKNOWN) {
                    anyKnownStatus = true;
                }
                if (st == AvailabilityStatus.AVAILABLE) {
                    int availUnits = av.getAvailableUnits() != null ? Math.min(av.getAvailableUnits(), qty) : qty;
                    if (availUnits > 0) {
                        anyAvailable = true;
                        availableChargers += availUnits;
                        if (availUnits < qty) {
                            anyOccupied = true;
                        }
                    } else {
                        anyOccupied = true;
                    }
                } else if (st == AvailabilityStatus.OCCUPIED) {
                    anyOccupied = true;
                } else if (st == AvailabilityStatus.UNAVAILABLE || st == AvailabilityStatus.MAINTENANCE) {
                    anyUnavailableOrMaint = true;
                }
            }
        }

        dto.setTotalChargers(totalChargers);
        dto.setAvailableChargers(availableChargers);
        dto.setMaxPowerKw(maxPower);
        dto.setMinPricePerKwh(minPrice);
        dto.setConnectorTypes(new ArrayList<>(connTypes));
        dto.setChargingTypes(new ArrayList<>(chargeTypes));
        dto.setSimulatedAvailability(anySimulated);

        // Compute honest aggregate availability status
        String aggStatus;
        if (station.getOperationalStatus() != OperationalStatus.ACTIVE) {
            aggStatus = "UNAVAILABLE";
            dto.setAvailableChargers(0);
        } else if (!anyKnownStatus || connectors.isEmpty()) {
            aggStatus = "UNKNOWN";
        } else if (anyAvailable && !anyOccupied && !anyUnavailableOrMaint && availableChargers == totalChargers) {
            aggStatus = "AVAILABLE";
        } else if (anyAvailable) {
            aggStatus = "LIMITED";
        } else if (anyOccupied) {
            aggStatus = "OCCUPIED";
        } else {
            aggStatus = "UNAVAILABLE";
        }
        dto.setAggregateAvailabilityStatus(aggStatus);
        dto.setAvailabilitySourceLabel(resolveSourceLabel(anySimulated, primaryDataSource, aggStatus));

        Double avg = reviewRepository.findAverageRatingByStationId(station.getId());
        dto.setAverageRating(avg != null ? Math.round(avg * 10.0) / 10.0 : null);
        dto.setReviewCount(reviewRepository.countByStationId(station.getId()));

        if (station.getImages() != null && !station.getImages().isEmpty()) {
            String primaryUrl = station.getImages().stream()
                    .filter(StationImage::isPrimary)
                    .map(StationImage::getImageUrl)
                    .findFirst()
                    .orElse(station.getImages().get(0).getImageUrl());
            dto.setPrimaryImageUrl(primaryUrl);
        }
    }

    private String resolveSourceLabel(boolean simulated, AvailabilityDataSource ds, String aggStatus) {
        if ("UNKNOWN".equals(aggStatus)) {
            return "Status Unverified";
        }
        if (simulated || ds == AvailabilityDataSource.DEMO_SIMULATION) {
            return "Demo / Simulated Status";
        }
        if (ds == AvailabilityDataSource.EXTERNAL_PROVIDER) {
            return "External Provider";
        }
        if (ds == AvailabilityDataSource.ADMIN) {
            return "Admin Managed Status";
        }
        if (ds == AvailabilityDataSource.OWNER) {
            return "Station Owner Reported";
        }
        return "System Managed";
    }
}
