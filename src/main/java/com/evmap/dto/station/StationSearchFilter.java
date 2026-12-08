package com.evmap.dto.station;

import java.math.BigDecimal;

public class StationSearchFilter {
    private String query;
    private String city;
    private String state;
    private String connectorType;
    private String chargingType;
    private String speedTier; // FAST (>=22kW or DC), NORMAL (<22kW)
    private BigDecimal minPowerKw;
    private BigDecimal maxPowerKw;
    private BigDecimal maxPricePerKwh;
    private Boolean availableOnly;
    private Boolean openNow;
    private Boolean reservationOnly;
    private Double userLat;
    private Double userLng;
    private Double radiusKm;
    private String sortBy = "distance"; // distance, speed, price, availability
    private int page = 0;
    private int size = 20;

    public String getQuery() { return query; }
    public void setQuery(String query) { this.query = query; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public String getConnectorType() { return connectorType; }
    public void setConnectorType(String connectorType) { this.connectorType = connectorType; }

    public String getChargingType() { return chargingType; }
    public void setChargingType(String chargingType) { this.chargingType = chargingType; }

    public String getSpeedTier() { return speedTier; }
    public void setSpeedTier(String speedTier) { this.speedTier = speedTier; }

    public BigDecimal getMinPowerKw() { return minPowerKw; }
    public void setMinPowerKw(BigDecimal minPowerKw) { this.minPowerKw = minPowerKw; }

    public BigDecimal getMaxPowerKw() { return maxPowerKw; }
    public void setMaxPowerKw(BigDecimal maxPowerKw) { this.maxPowerKw = maxPowerKw; }

    public BigDecimal getMaxPricePerKwh() { return maxPricePerKwh; }
    public void setMaxPricePerKwh(BigDecimal maxPricePerKwh) { this.maxPricePerKwh = maxPricePerKwh; }

    public Boolean getAvailableOnly() { return availableOnly; }
    public void setAvailableOnly(Boolean availableOnly) { this.availableOnly = availableOnly; }

    public Boolean getOpenNow() { return openNow; }
    public void setOpenNow(Boolean openNow) { this.openNow = openNow; }

    public Boolean getReservationOnly() { return reservationOnly; }
    public void setReservationOnly(Boolean reservationOnly) { this.reservationOnly = reservationOnly; }

    public Double getUserLat() { return userLat; }
    public void setUserLat(Double userLat) { this.userLat = userLat; }

    public Double getUserLng() { return userLng; }
    public void setUserLng(Double userLng) { this.userLng = userLng; }

    public Double getRadiusKm() { return radiusKm; }
    public void setRadiusKm(Double radiusKm) { this.radiusKm = radiusKm; }

    public String getSortBy() { return sortBy; }
    public void setSortBy(String sortBy) { this.sortBy = sortBy; }

    public int getPage() { return page; }
    public void setPage(int page) { this.page = page; }

    public int getSize() { return size; }
    public void setSize(int size) { this.size = size; }
}
