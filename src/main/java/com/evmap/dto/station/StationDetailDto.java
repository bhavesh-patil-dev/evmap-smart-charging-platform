package com.evmap.dto.station;

import java.util.List;

public class StationDetailDto extends StationSummaryDto {
    private String description;
    private String contactPhone;
    private String contactEmail;
    private String rejectionReason;
    private String externalStationId;
    private String externalAttribution;
    private Long ownerId;
    private String ownerName;
    private boolean favourite;
    private List<ConnectorDto> connectors;
    private List<StationImageDto> images;

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getExternalStationId() { return externalStationId; }
    public void setExternalStationId(String externalStationId) { this.externalStationId = externalStationId; }

    public String getExternalAttribution() { return externalAttribution; }
    public void setExternalAttribution(String externalAttribution) { this.externalAttribution = externalAttribution; }

    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }

    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }

    public boolean isFavourite() { return favourite; }
    public void setFavourite(boolean favourite) { this.favourite = favourite; }

    public List<ConnectorDto> getConnectors() { return connectors; }
    public void setConnectors(List<ConnectorDto> connectors) { this.connectors = connectors; }

    public List<StationImageDto> getImages() { return images; }
    public void setImages(List<StationImageDto> images) { this.images = images; }
}
