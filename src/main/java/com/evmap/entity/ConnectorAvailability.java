package com.evmap.entity;

import com.evmap.entity.enums.AvailabilityDataSource;
import com.evmap.entity.enums.AvailabilityStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "connector_availability")
public class ConnectorAvailability {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "connector_id", nullable = false, unique = true)
    private ChargingConnector connector;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 25)
    private AvailabilityStatus status = AvailabilityStatus.UNKNOWN;

    @Column(name = "available_units", nullable = false)
    private Integer availableUnits = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "data_source", nullable = false, length = 40)
    private AvailabilityDataSource dataSource = AvailabilityDataSource.SYSTEM;

    @Column(name = "is_simulated", nullable = false)
    private boolean simulated = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "updated_by")
    private User updatedBy;

    @Column(name = "last_updated", nullable = false)
    private LocalDateTime lastUpdated;

    @PrePersist
    @PreUpdate
    protected void onPersistOrUpdate() {
        if (this.lastUpdated == null) this.lastUpdated = LocalDateTime.now();
        if (this.status == null) this.status = AvailabilityStatus.UNKNOWN;
        if (this.dataSource == null) this.dataSource = AvailabilityDataSource.SYSTEM;
        if (this.availableUnits == null) this.availableUnits = 0;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ChargingConnector getConnector() { return connector; }
    public void setConnector(ChargingConnector connector) { this.connector = connector; }

    public AvailabilityStatus getStatus() { return status; }
    public void setStatus(AvailabilityStatus status) { this.status = status; }

    public Integer getAvailableUnits() { return availableUnits; }
    public void setAvailableUnits(Integer availableUnits) { this.availableUnits = availableUnits; }

    public AvailabilityDataSource getDataSource() { return dataSource; }
    public void setDataSource(AvailabilityDataSource dataSource) { this.dataSource = dataSource; }

    public boolean isSimulated() { return simulated; }
    public void setSimulated(boolean simulated) { this.simulated = simulated; }

    public User getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(User updatedBy) { this.updatedBy = updatedBy; }

    public LocalDateTime getLastUpdated() { return lastUpdated; }
    public void setLastUpdated(LocalDateTime lastUpdated) { this.lastUpdated = lastUpdated; }
}
