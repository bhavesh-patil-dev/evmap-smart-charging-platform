package com.evmap.dto.station;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ConnectorRequest {

    @NotBlank(message = "Connector type is required")
    @Size(max = 60)
    private String connectorType;

    @NotBlank(message = "Charging type (AC or DC) is required")
    @Pattern(regexp = "^(?i)(AC|DC)$", message = "Charging type must be AC or DC")
    private String chargingType;

    @NotNull(message = "Power (kW) is required")
    @DecimalMin(value = "1.0", message = "Power must be at least 1 kW")
    @DecimalMax(value = "1000.0", message = "Power cannot exceed 1000 kW")
    private BigDecimal powerKw;

    @NotNull(message = "Quantity is required")
    @Min(value = 1, message = "Quantity must be at least 1")
    @Max(value = 50, message = "Quantity cannot exceed 50")
    private Integer quantity = 1;

    @DecimalMin(value = "0.0", message = "Price per kWh cannot be negative")
    private BigDecimal pricePerKwh;

    private boolean reservationSupported = false;

    private String initialStatus = "AVAILABLE";

    public String getConnectorType() { return connectorType; }
    public void setConnectorType(String connectorType) { this.connectorType = connectorType; }

    public String getChargingType() { return chargingType; }
    public void setChargingType(String chargingType) { this.chargingType = chargingType; }

    public BigDecimal getPowerKw() { return powerKw; }
    public void setPowerKw(BigDecimal powerKw) { this.powerKw = powerKw; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getPricePerKwh() { return pricePerKwh; }
    public void setPricePerKwh(BigDecimal pricePerKwh) { this.pricePerKwh = pricePerKwh; }

    public boolean isReservationSupported() { return reservationSupported; }
    public void setReservationSupported(boolean reservationSupported) { this.reservationSupported = reservationSupported; }

    public String getInitialStatus() { return initialStatus; }
    public void setInitialStatus(String initialStatus) { this.initialStatus = initialStatus; }
}
