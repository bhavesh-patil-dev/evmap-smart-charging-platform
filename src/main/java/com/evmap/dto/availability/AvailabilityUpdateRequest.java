package com.evmap.dto.availability;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public class AvailabilityUpdateRequest {

    @NotBlank(message = "Availability status is required")
    private String status;

    @Min(value = 0, message = "Available units cannot be negative")
    private Integer availableUnits;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getAvailableUnits() { return availableUnits; }
    public void setAvailableUnits(Integer availableUnits) { this.availableUnits = availableUnits; }
}
