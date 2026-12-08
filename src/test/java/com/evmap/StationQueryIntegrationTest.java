package com.evmap;

import com.evmap.entity.ChargingConnector;
import com.evmap.entity.ChargingStation;
import com.evmap.entity.ConnectorAvailability;
import com.evmap.entity.enums.*;
import com.evmap.repository.ChargingConnectorRepository;
import com.evmap.repository.ChargingStationRepository;
import com.evmap.repository.ConnectorAvailabilityRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StationQueryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ChargingStationRepository stationRepository;

    @Autowired
    private ChargingConnectorRepository connectorRepository;

    @Autowired
    private ConnectorAvailabilityRepository availabilityRepository;

    @Autowired
    private TestDataCleaner testDataCleaner;

    @BeforeEach
    void setup() {
        testDataCleaner.cleanAllAndEnsureRoles();
        seedStation("Pune Hub", "Pune", "Maharashtra", "411057", "18.5912710", "73.7389090", AvailabilityStatus.AVAILABLE, "60.00", "18.00");
        seedStation("Nagpur Hub", "Nagpur", "Maharashtra", "441108", "21.0574100", "79.0432800", AvailabilityStatus.OCCUPIED, "30.00", "16.00");
    }

    @Test
    void nearbyAndSearchQueriesWorkAccurately() throws Exception {
        // Near Pune (should return Pune Hub, not Nagpur Hub ~600km away)
        mockMvc.perform(get("/api/stations/nearby")
                        .param("lat", "18.5204")
                        .param("lng", "73.8567")
                        .param("radiusKm", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].stationName").value("Pune Hub"));

        // Search by PIN code
        mockMvc.perform(get("/api/stations/search")
                        .param("query", "441108"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].city").value("Nagpur"));

        // Filter available only
        mockMvc.perform(get("/api/stations/search")
                        .param("availableOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].aggregateAvailabilityStatus").value("AVAILABLE"));

        // Public map & homepage render 200
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/map")).andExpect(status().isOk());
    }

    private void seedStation(String name, String city, String state, String pin,
                             String lat, String lng, AvailabilityStatus status, String kw, String price) {
        ChargingStation s = new ChargingStation();
        s.setStationName(name);
        s.setOperatorName("Test Operator");
        s.setAddress("Main Road");
        s.setCity(city);
        s.setState(state);
        s.setPostalCode(pin);
        s.setCountry("India");
        s.setLatitude(new BigDecimal(lat));
        s.setLongitude(new BigDecimal(lng));
        s.setVerificationStatus(VerificationStatus.APPROVED);
        s.setOperationalStatus(OperationalStatus.ACTIVE);
        s.setSourceType(StationSourceType.DEMO);
        s.setDemo(true);
        s.setLastUpdated(LocalDateTime.now());
        ChargingStation saved = stationRepository.save(s);

        ChargingConnector c = new ChargingConnector();
        c.setStation(saved);
        c.setConnectorType("CCS2");
        c.setChargingType(ChargingType.DC);
        c.setPowerKw(new BigDecimal(kw));
        c.setQuantity(2);
        c.setPricePerKwh(new BigDecimal(price));
        ChargingConnector savedConn = connectorRepository.save(c);

        ConnectorAvailability av = new ConnectorAvailability();
        av.setConnector(savedConn);
        av.setStatus(status);
        av.setAvailableUnits(status == AvailabilityStatus.AVAILABLE ? 2 : 0);
        av.setDataSource(AvailabilityDataSource.DEMO_SIMULATION);
        av.setSimulated(true);
        av.setLastUpdated(LocalDateTime.now());
        availabilityRepository.save(av);
    }
}
