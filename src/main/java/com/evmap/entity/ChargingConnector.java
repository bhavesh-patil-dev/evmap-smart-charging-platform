package com.evmap.entity;

import com.evmap.entity.enums.ChargingType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "charging_connectors")
public class ChargingConnector {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "station_id", nullable = false)
    private ChargingStation station;

    @Column(name = "connector_type", nullable = false, length = 60)
    private String connectorType;

    @Enumerated(EnumType.STRING)
    @Column(name = "charging_type", nullable = false, length = 20)
    private ChargingType chargingType;

    @Column(name = "power_kw", nullable = false, precision = 7, scale = 2)
    private BigDecimal powerKw;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "price_per_kwh", precision = 10, scale = 2)
    private BigDecimal pricePerKwh;

    @Column(name = "reservation_supported", nullable = false)
    private boolean reservationSupported = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToOne(mappedBy = "connector", cascade = CascadeType.ALL, orphanRemoval = true)
    private ConnectorAvailability availability;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) this.createdAt = now;
        this.updatedAt = now;
        if (this.quantity == null) this.quantity = 1;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ChargingStation getStation() { return station; }
    public void setStation(ChargingStation station) { this.station = station; }

    public String getConnectorType() { return connectorType; }
    public void setConnectorType(String connectorType) { this.connectorType = connectorType; }

    public ChargingType getChargingType() { return chargingType; }
    public void setChargingType(ChargingType chargingType) { this.chargingType = chargingType; }

    public BigDecimal getPowerKw() { return powerKw; }
    public void setPowerKw(BigDecimal powerKw) { this.powerKw = powerKw; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(BigDecimal pricePerKwh) { this.pricePerKwh = pricePerKwh; }

    public boolean isReservationSupported() { return reservationSupported; }
    public void setReservationSupported(boolean reservationSupported) { this.reservationSupported = reservationSupported; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public ConnectorAvailability getAvailability() { return availability; }
    public void setAvailability(ConnectorAvailability availability) { this.availability = availability; }
}
