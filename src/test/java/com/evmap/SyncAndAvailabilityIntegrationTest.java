package com.evmap;

import com.evmap.dto.availability.AvailabilityUpdateRequest;
import com.evmap.dto.sync.SyncLogDto;
import com.evmap.dto.sync.SyncRequest;
import com.evmap.entity.*;
import com.evmap.entity.enums.*;
import com.evmap.integration.openchargemap.OpenChargeMapClient;
import com.evmap.repository.*;
import com.evmap.service.StationSyncService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SyncAndAvailabilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StationSyncService syncService;

    @Autowired
    private ChargingStationRepository stationRepository;

    @Autowired
    private ChargingConnectorRepository connectorRepository;

    @Autowired
    private ConnectorAvailabilityRepository availabilityRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private OpenChargeMapClient ocmClient;

    @Autowired
    private TestDataCleaner testDataCleaner;

    @BeforeEach
    void setup() {
        testDataCleaner.cleanAllAndEnsureRoles();
    }

    @Test
    void ocmSyncDeduplicatesRecordsAndHandlesMissingKeyGracefully() throws Exception {
        // 1. Missing API key logs SKIPPED_NO_KEY gracefully
        Mockito.when(ocmClient.isApiKeyConfigured()).thenReturn(false);
        SyncLogDto skippedLog = syncService.syncOpenChargeMap(new SyncRequest(), null, "MANUAL");
        assertThat(skippedLog.getStatus()).isEqualTo("SKIPPED_NO_KEY");

        // 2. Configured API key imports and then updates without duplicates
        String ocmJson = """
                [
                  {
                    "ID": 99001,
                    "AddressInfo": {
                      "Title": "OCM Pune Central Hub",
                      "AddressLine1": "JM Road",
                      "Town": "Pune",
                      "StateOrProvince": "Maharashtra",
                      "Postcode": "411004",
                      "Latitude": 18.5236,
                      "Longitude": 73.8478
                    },
                    "OperatorInfo": { "Title": "Tata Power EZ Charge" },
                    "StatusType": { "IsOperational": true },
                    "Connections": [
                      { "ConnectionType": { "Title": "CCS (Type 2)" }, "PowerKW": 50, "Quantity": 2, "CurrentTypeID": 30 }
                    ]
                  }
                ]
                """;
        JsonNode mockNode = objectMapper.readTree(ocmJson);
        Mockito.when(ocmClient.isApiKeyConfigured()).thenReturn(true);
        Mockito.when(ocmClient.fetchStations(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.anyInt()))
                .thenReturn(mockNode);

        SyncLogDto first = syncService.syncOpenChargeMap(new SyncRequest(), null, "MANUAL");
        assertThat(first.getImportedCount()).isEqualTo(1);
        assertThat(first.getUpdatedCount()).isEqualTo(0);

        SyncLogDto second = syncService.syncOpenChargeMap(new SyncRequest(), null, "MANUAL");
        assertThat(second.getImportedCount()).isEqualTo(0);
        assertThat(second.getUpdatedCount()).isEqualTo(1);
        assertThat(stationRepository.count()).isEqualTo(1);
    }

    @Test
    void onlyAdminOrStationOwnerCanUpdateConnectorAvailability() throws Exception {
        Role ownerRole = roleRepository.findByName(RoleName.OWNER).orElseThrow();
        Role userRole = roleRepository.findByName(RoleName.USER).orElseThrow();

        User owner = new User();
        owner.setFullName("Station Owner");
        owner.setEmail("owner@avail.test");
        owner.setPassword("hashed");
        owner.setRole(ownerRole);
        owner = userRepository.save(owner);

        User normalUser = new User();
        normalUser.setFullName("Driver");
        normalUser.setEmail("driver@avail.test");
        normalUser.setPassword("hashed");
        normalUser.setRole(userRole);
        userRepository.save(normalUser);

        ChargingStation station = new ChargingStation();
        station.setStationName("Owner Station");
        station.setOwner(owner);
        station.setAddress("MG Road");
        station.setCity("Pune");
        station.setState("Maharashtra");
        station.setLatitude(new BigDecimal("18.5196"));
        station.setLongitude(new BigDecimal("73.8553"));
        station.setVerificationStatus(VerificationStatus.APPROVED);
        station.setOperationalStatus(OperationalStatus.ACTIVE);
        station.setSourceType(StationSourceType.OWNER);
        station = stationRepository.save(station);

        ChargingConnector conn = new ChargingConnector();
        conn.setStation(station);
        conn.setConnectorType("CCS2");
        conn.setChargingType(ChargingType.DC);
        conn.setPowerKw(new BigDecimal("50.00"));
        conn.setQuantity(2);
        conn = connectorRepository.save(conn);

        ConnectorAvailability av = new ConnectorAvailability();
        av.setConnector(conn);
        av.setStatus(AvailabilityStatus.UNKNOWN);
        av.setAvailableUnits(0);
        av.setDataSource(AvailabilityDataSource.OWNER);
        av.setLastUpdated(LocalDateTime.now());
        availabilityRepository.save(av);

        AvailabilityUpdateRequest req = new AvailabilityUpdateRequest();
        req.setStatus("AVAILABLE");
        req.setAvailableUnits(2);

        // Normal user blocked (403)
        mockMvc.perform(put("/api/connectors/" + conn.getId() + "/availability")
                        .with(user("driver@avail.test").roles("USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Admin allowed
        mockMvc.perform(put("/api/connectors/" + conn.getId() + "/availability")
                        .with(user(new com.evmap.security.CustomUserDetails(owner)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.data.availableUnits").value(2))
                .andExpect(jsonPath("$.data.dataSource").value("OWNER"));

        // Public routing endpoint returns fallback or route gracefully
        mockMvc.perform(get("/api/routing/route")
                        .param("fromLat", "18.5204")
                        .param("fromLng", "73.8567")
                        .param("toLat", "18.5912")
                        .param("toLng", "73.7389"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.distanceKm").isNumber());
    }
}
