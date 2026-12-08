package com.evmap;

import com.evmap.dto.community.ComplaintRequest;
import com.evmap.dto.station.ConnectorRequest;
import com.evmap.dto.station.StationSaveRequest;
import com.evmap.entity.Role;
import com.evmap.entity.User;
import com.evmap.entity.enums.RoleName;
import com.evmap.entity.enums.UserStatus;
import com.evmap.repository.*;
import com.evmap.security.CustomUserDetails;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminAndUiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ChargingStationRepository stationRepository;
    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private TestDataCleaner testDataCleaner;

    private User admin;
    private User owner;
    private User driver;

    @BeforeEach
    void setup() {
        testDataCleaner.cleanAllAndEnsureRoles();

        Role adminRole = ensureRole(RoleName.ADMIN);
        Role ownerRole = ensureRole(RoleName.OWNER);
        Role userRole = ensureRole(RoleName.USER);

        admin = createUser("Admin User", "admin@test.evmap", adminRole);
        owner = createUser("Owner User", "owner@test.evmap", ownerRole);
        driver = createUser("Driver User", "driver@test.evmap", userRole);
    }

    @Test
    void adminApprovesStationResolvesComplaintAndLoadsDashboards() throws Exception {
        // Owner submits a station
        StationSaveRequest req = new StationSaveRequest();
        req.setStationName("Kothrud EV Station");
        req.setOperatorName("Kothrud Energy");
        req.setAddress("Paud Road, Kothrud");
        req.setCity("Pune");
        req.setState("Maharashtra");
        req.setPostalCode("411038");
        req.setLatitude(new BigDecimal("18.5074000"));
        req.setLongitude(new BigDecimal("73.8077000"));
        req.setReservationSupported(true);

        ConnectorRequest cr = new ConnectorRequest();
        cr.setConnectorType("CCS2");
        cr.setChargingType("DC");
        cr.setPowerKw(new BigDecimal("50"));
        cr.setQuantity(2);
        cr.setPricePerKwh(new BigDecimal("17.50"));
        cr.setReservationSupported(true);
        req.setConnectors(List.of(cr));

        MvcResult createRes = mockMvc.perform(post("/api/owner/stations")
                        .with(user(new CustomUserDetails(owner)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        long stationId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Admin sees pending station
        mockMvc.perform(get("/api/admin/stations/pending")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1));

        // Admin approves station
        mockMvc.perform(put("/api/admin/stations/" + stationId + "/approve")
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.verificationStatus").value("APPROVED"));

        // Public station details page renders 200
        mockMvc.perform(get("/stations/" + stationId)).andExpect(status().isOk());

        // Driver submits complaint
        ComplaintRequest comp = new ComplaintRequest();
        comp.setStationId(stationId);
        comp.setComplaintType("WRONG_PRICING");
        comp.setDescription("Displayed rate is 17.50 but kiosk shows 18.50 per kWh.");

        MvcResult compRes = mockMvc.perform(post("/api/complaints")
                        .with(user(new CustomUserDetails(driver)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(comp)))
                .andExpect(status().isCreated())
                .andReturn();
        long complaintId = objectMapper.readTree(compRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Admin resolves complaint
        mockMvc.perform(put("/api/admin/complaints/" + complaintId)
                        .with(user(new CustomUserDetails(admin)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "RESOLVED", "adminNotes", "Verified and updated."))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // Admin analytics endpoint returns accurate counts
        mockMvc.perform(get("/api/admin/dashboard")
                        .with(user(new CustomUserDetails(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalVerifiedStations").value(1))
                .andExpect(jsonPath("$.data.pendingStations").value(0))
                .andExpect(jsonPath("$.data.openComplaints").value(0));

        // MVC pages render 200 for authorized roles
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/map")).andExpect(status().isOk());
        mockMvc.perform(get("/stations")).andExpect(status().isOk());
        mockMvc.perform(get("/how-it-works")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
        mockMvc.perform(get("/profile").with(user(new CustomUserDetails(driver)))).andExpect(status().isOk());
        mockMvc.perform(get("/my-bookings").with(user(new CustomUserDetails(driver)))).andExpect(status().isOk());
        mockMvc.perform(get("/booking/" + stationId).with(user(new CustomUserDetails(driver)))).andExpect(status().isOk());
        mockMvc.perform(get("/owner/dashboard").with(user(new CustomUserDetails(owner)))).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard").with(user(new CustomUserDetails(admin)))).andExpect(status().isOk());
    }

    private Role ensureRole(RoleName rn) {
        return roleRepository.findByName(rn).orElseGet(() -> roleRepository.save(new Role(rn, rn.name())));
    }

    private User createUser(String name, String email, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("Pass@12345"));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        return userRepository.save(u);
    }
}
