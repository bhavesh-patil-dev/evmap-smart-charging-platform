package com.evmap.dto.booking;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

public class BookingCreateRequest {

    @NotNull(message = "Station ID is required")
    private Long stationId;

    @NotNull(message = "Connector ID is required")
    private Long connectorId;

    @NotNull(message = "Start time is required")
    private LocalDateTime startTime;

    @NotNull(message = "Duration is required")
    @Min(value = 15, message = "Minimum booking duration is 15 minutes")
    @Max(value = 360, message = "Maximum booking duration is 360 minutes")
    private Integer durationMinutes = 60;

    @Size(max = 500)
    private String notes;

    private String paymentMethod = "DEMO_UPI";

    public Long getStationId() { return stationId; }
    public void setStationId(Long stationId) { this.stationId = stationId; }

    public Long getConnectorId() { return connectorId; }
    public void setConnectorId(Long connectorId) { this.connectorId = connectorId; }

    public LocalDateTime getStartTime() { return startTime; }
    public void setStartTime(LocalDateTime startTime) { this.startTime = startTime; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
}
