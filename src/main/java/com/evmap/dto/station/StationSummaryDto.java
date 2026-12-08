package com.evmap.dto.station;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class StationSummaryDto {
    private Long id;
    private String stationName;
    private String operatorName;
    private String address;
    private String area;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private BigDecimal latitude;
    private BigDecimal longitude;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private boolean open24x7;
    private String operationalStatus;
    private String verificationStatus;
    private boolean reservationSupported;
    private String sourceType;
    private boolean demo;
    private String aggregateAvailabilityStatus;
    private String availabilitySourceLabel;
    private boolean simulatedAvailability;
    private int totalChargers;
    private int availableChargers;
    private BigDecimal maxPowerKw;
    private BigDecimal minPricePerKwh;
    private List<String> connectorTypes;
    private List<String> chargingTypes;
    private Double distanceKm;
    private Double averageRating;
    private long reviewCount;
    private String primaryImageUrl;
    private LocalDateTime lastUpdated;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getStationName() { return stationName; }
    public void setStationName(String stationName) { this.stationName = stationName; }

    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getArea() { return area; }
    public void setArea(String area) { this.area = area; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }

    public BigDecimal getLatitude() { return latitude; }
    public void setLatitude(BigDecimal latitude) { this.latitude = latitude; }

    public BigDecimal getLongitude() { return longitude; }
    public void setLongitude(BigDecimal longitude) { this.longitude = longitude; }

    public LocalTime getOpeningTime() { return openingTime; }
    public void setOpeningTime(LocalTime openingTime) { this.openingTime = openingTime; }

    public LocalTime getClosingTime() { return closingTime; }
    public void setClosingTime(LocalTime closingTime) { this.closingTime = closingTime; }

    public boolean isOpen24x7() { return open24x7; }
    public void setOpen24x7(boolean open24x7) { this.open24x7 = open24x7; }

    public String getOperationalStatus() { return operationalStatus; }
    public void setOperationalStatus(String operationalStatus) { this.operationalStatus = operationalStatus; }

    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }

    public boolean isReservationSupported() { return reservationSupported; }
    public void setReservationSupported(boolean reservationSupported) { this.reservationSupported = reservationSupported; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public boolean isDemo() { return demo; }
    public void setDemo(boolean demo) { this.demo = demo; }

    public String getAggregateAvailabilityStatus() { return aggregateAvailabilityStatus; }
    public void setAggregateAvailabilityStatus(String aggregateAvailabilityStatus) { this.aggregateAvailabilityStatus = aggregateAvailabilityStatus; }

    public String getAvailabilitySourceLabel() { return availabilitySourceLabel; }
    public void setAvailabilitySourceLabel(String availabilitySourceLabel) { this.availabilitySourceLabel = availabilitySourceLabel; }

    public boolean isSimulatedAvailability() { return simulatedAvailability; }
    public void setSimulatedAvailability(boolean simulatedAvailability) { this.simulatedAvailability = simulatedAvailability; }

    public int getTotalChargers() { return totalChargers; }
    public void setTotalChargers(int totalChargers) { this.totalChargers = totalChargers; }

    public int getAvailableChargers() { return availableChargers; }
    public void setAvailableChargers(int availableChargers) { this.availableChargers = availableChargers; }

    public BigDecimal getMaxPowerKw() { return maxPowerKw; }
    public void setMaxPowerKw(BigDecimal maxPowerKw) { this.maxPowerKw = maxPowerKw; }

    public BigDecimal getMinPricePerKwh() { return minPricePerKwh; }
    public void setMinPricePerKwh(BigDecimal minPricePerKwh) { this.minPricePerKwh = minPricePerKwh; }

    public List<String> getConnectorTypes() { return connectorTypes; }
    public void setConnectorTypes(List<String> connectorTypes) { this.connectorTypes = connectorTypes; }

    public List<String> getChargingTypes() { return chargingTypes; }
    public void setChargingTypes(List<String> chargingTypes) { this.chargingTypes = chargingTypes; }

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }

    public long getReviewCount() { return reviewCount; }
    public void setReviewCount(long reviewCount) { this.reviewCount = reviewCount; }

    public String getPrimaryImageUrl() { return primaryImageUrl; }
    public void setPrimaryImageUrl(String primaryImageUrl) { this.primaryImageUrl = primaryImageUrl; }

    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
}
