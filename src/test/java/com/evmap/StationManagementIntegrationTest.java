package com.evmap;

import com.evmap.dto.auth.LoginRequest;
import com.evmap.dto.auth.RegisterRequest;
import com.evmap.dto.station.ConnectorRequest;
import com.evmap.dto.station.StationSaveRequest;
import com.evmap.entity.Role;
import com.evmap.entity.enums.RoleName;
import com.evmap.repository.ChargingStationRepository;
import com.evmap.repository.RoleRepository;
import com.evmap.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StationManagementIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDataCleaner testDataCleaner;

    @BeforeEach
    void setup() {
        testDataCleaner.cleanAllAndEnsureRoles();
    }

    @Test
    void ownerStationStartsPendingAndOnlyVisibleAfterApproval() throws Exception {
        // Register owner 1 & owner 2
        MockHttpSession owner1Session = registerAndLogin("Owner One", "owner1@evmap.test", "OWNER");
        MockHttpSession owner2Session = registerAndLogin("Owner Two", "owner2@evmap.test", "OWNER");

        StationSaveRequest req = new StationSaveRequest();
        req.setStationName("Baner EV Superhub");
        req.setOperatorName("Baner Energy");
        req.setAddress("Baner High Street");
        req.setArea("Baner");
        req.setCity("Pune");
        req.setState("Maharashtra");
        req.setPostalCode("411045");
        req.setLatitude(new BigDecimal("18.5590000"));
        req.setLongitude(new BigDecimal("73.7868000"));
        req.setOpen24x7(true);
        req.setReservationSupported(true);

        ConnectorRequest cr = new ConnectorRequest();
        cr.setConnectorType("CCS2");
        cr.setChargingType("DC");
        cr.setPowerKw(new BigDecimal("60.0"));
        cr.setQuantity(2);
        cr.setPricePerKwh(new BigDecimal("18.00"));
        cr.setReservationSupported(true);
        cr.setInitialStatus("AVAILABLE");
        req.setConnectors(List.of(cr));

        MvcResult createResult = mockMvc.perform(post("/api/owner/stations")
                        .session(owner1Session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.verificationStatus").value("PENDING"))
                .andReturn();

        JsonNode createdJson = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long stationId = createdJson.path("data").path("id").asLong();

        // Public cannot view PENDING station
        mockMvc.perform(get("/api/stations/" + stationId))
                .andExpect(status().isNotFound());

        // Owner 2 cannot edit Owner 1's station (IDOR prevention)
        mockMvc.perform(put("/api/owner/stations/" + stationId)
                        .session(owner2Session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());

        // Owner 1 CAN view their own pending station
        mockMvc.perform(get("/api/stations/" + stationId).session(owner1Session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stationName").value("Baner EV Superhub"));

        // Owner 1 CAN edit their own station
        req.setStationName("Baner EV Superhub Updated");
        mockMvc.perform(put("/api/owner/stations/" + stationId)
                        .session(owner1Session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stationName").value("Baner EV Superhub Updated"));

        // Owner 1 CAN add a second connector to their station
        ConnectorRequest extraConn = new ConnectorRequest();
        extraConn.setConnectorType("Type 2");
        extraConn.setChargingType("AC");
        extraConn.setPowerKw(new BigDecimal("22.0"));
        extraConn.setQuantity(2);
        extraConn.setPricePerKwh(new BigDecimal("13.00"));
        extraConn.setReservationSupported(true);

        mockMvc.perform(post("/api/owner/stations/" + stationId + "/connectors")
                        .session(owner1Session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(extraConn)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.connectorType").value("Type 2"));
    }

    private MockHttpSession registerAndLogin(String name, String email, String type) throws Exception {
        RegisterRequest reg = new RegisterRequest();
        reg.setFullName(name);
        reg.setEmail(email);
        reg.setPassword("Pass@12345");
        reg.setAccountType(type);
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated());

        LoginRequest login = new LoginRequest();
        login.setEmail(email);
        login.setPassword("Pass@12345");
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }
}
