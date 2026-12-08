package com.evmap;

import com.evmap.dto.booking.BookingCreateRequest;
import com.evmap.dto.community.ReviewRequest;
import com.evmap.entity.*;
import com.evmap.entity.enums.*;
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
import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingAndCommunityIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private ChargingStationRepository stationRepository;
    @Autowired private ChargingConnectorRepository connectorRepository;
    @Autowired private ConnectorAvailabilityRepository availabilityRepository;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private FavouriteStationRepository favouriteRepository;
    @Autowired private ReviewRepository reviewRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Autowired private TestDataCleaner testDataCleaner;

    private User user1;
    private User user2;
    private ChargingStation station;
    private ChargingConnector connector;

    @BeforeEach
    void setup() {
        testDataCleaner.cleanAllAndEnsureRoles();

        Role userRole = roleRepository.findByName(RoleName.USER)
                .orElseGet(() -> roleRepository.save(new Role(RoleName.USER, "USER")));

        user1 = createUser("User One", "u1@book.test", userRole);
        user2 = createUser("User Two", "u2@book.test", userRole);

        station = new ChargingStation();
        station.setStationName("Reservable Hub");
        station.setOperatorName("EVMap");
        station.setAddress("FC Road");
        station.setCity("Pune");
        station.setState("Maharashtra");
        station.setLatitude(new BigDecimal("18.5204"));
        station.setLongitude(new BigDecimal("73.8567"));
        station.setVerificationStatus(VerificationStatus.APPROVED);
        station.setOperationalStatus(OperationalStatus.ACTIVE);
        station.setReservationSupported(true);
        station.setSourceType(StationSourceType.OWNER);
        station = stationRepository.save(station);

        connector = new ChargingConnector();
        connector.setStation(station);
        connector.setConnectorType("CCS2");
        connector.setChargingType(ChargingType.DC);
        connector.setPowerKw(new BigDecimal("60.00"));
        connector.setQuantity(1); // single unit -> strict conflict test
        connector.setPricePerKwh(new BigDecimal("18.00"));
        connector.setReservationSupported(true);
        connector = connectorRepository.save(connector);

        ConnectorAvailability av = new ConnectorAvailability();
        av.setConnector(connector);
        av.setStatus(AvailabilityStatus.AVAILABLE);
        av.setAvailableUnits(1);
        av.setDataSource(AvailabilityDataSource.OWNER);
        av.setLastUpdated(LocalDateTime.now());
        availabilityRepository.save(av);
    }

    @Test
    void bookingPreventsOverlappingDoubleBookingAndEnforcesOwnership() throws Exception {
        LocalDateTime slotStart = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0).withSecond(0).withNano(0);

        BookingCreateRequest req = new BookingCreateRequest();
        req.setStationId(station.getId());
        req.setConnectorId(connector.getId());
        req.setStartTime(slotStart);
        req.setDurationMinutes(60);

        // 1. First booking succeeds
        MvcResult firstRes = mockMvc.perform(post("/api/bookings")
                        .with(user(new CustomUserDetails(user1)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.bookingStatus").value("CONFIRMED"))
                .andExpect(jsonPath("$.data.demoPayment").value(true))
                .andReturn();

        JsonNode created = objectMapper.readTree(firstRes.getResponse().getContentAsString());
        long bookingId = created.path("data").path("id").asLong();

        // 2. Overlapping booking by user2 fails with 409 Conflict
        BookingCreateRequest overlapReq = new BookingCreateRequest();
        overlapReq.setStationId(station.getId());
        overlapReq.setConnectorId(connector.getId());
        overlapReq.setStartTime(slotStart.plusMinutes(30));
        overlapReq.setDurationMinutes(60);

        mockMvc.perform(post("/api/bookings")
                        .with(user(new CustomUserDetails(user2)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapReq)))
                .andExpect(status().isConflict());

        // 3. Past booking rejected with 400
        BookingCreateRequest pastReq = new BookingCreateRequest();
        pastReq.setStationId(station.getId());
        pastReq.setConnectorId(connector.getId());
        pastReq.setStartTime(LocalDateTime.now().minusHours(2));
        pastReq.setDurationMinutes(60);

        mockMvc.perform(post("/api/bookings")
                        .with(user(new CustomUserDetails(user2)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(pastReq)))
                .andExpect(status().isBadRequest());

        // 4. User2 cannot cancel User1's booking (403)
        mockMvc.perform(put("/api/bookings/" + bookingId + "/cancel")
                        .with(user(new CustomUserDetails(user2)))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // 5. User1 cancels -> slot becomes free for User2
        mockMvc.perform(put("/api/bookings/" + bookingId + "/cancel")
                        .with(user(new CustomUserDetails(user1)))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.bookingStatus").value("CANCELLED"));

        mockMvc.perform(post("/api/bookings")
                        .with(user(new CustomUserDetails(user2)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(overlapReq)))
                .andExpect(status().isCreated());
    }

    @Test
    void reviewsAndFavouritesWorkEndToEnd() throws Exception {
        mockMvc.perform(post("/api/favourites/" + station.getId())
                        .with(user(new CustomUserDetails(user1)))
                        .with(csrf()))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/favourites")
                        .with(user(new CustomUserDetails(user1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));

        ReviewRequest rev = new ReviewRequest();
        rev.setRating(5);
        rev.setReviewText("Fast CCS2 charger and clean bay.");

        mockMvc.perform(post("/api/stations/" + station.getId() + "/reviews")
                        .with(user(new CustomUserDetails(user1)))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rev)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(5));

        mockMvc.perform(get("/api/stations/" + station.getId() + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1));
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
