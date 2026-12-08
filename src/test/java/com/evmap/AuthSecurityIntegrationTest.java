package com.evmap;

import com.evmap.dto.auth.LoginRequest;
import com.evmap.dto.auth.RegisterRequest;
import com.evmap.entity.Role;
import com.evmap.entity.enums.RoleName;
import com.evmap.repository.RoleRepository;
import com.evmap.repository.UserRepository;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TestDataCleaner testDataCleaner;

    @BeforeEach
    void setupRoles() {
        testDataCleaner.cleanAllAndEnsureRoles();
    }

    @Test
    void registerLoginAndVerifyRoleAuthorization() throws Exception {
        RegisterRequest register = new RegisterRequest();
        register.setFullName("Rohan Deshmukh");
        register.setEmail("rohan@example.com");
        register.setPassword("StrongPass@123");
        register.setPhone("+91 9876543210");
        register.setAccountType("USER");

        // 1. Register user
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("USER"));

        // 2. Duplicate email rejected
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(register)))
                .andExpect(status().isConflict());

        // 3. Cannot self-register as ADMIN
        RegisterRequest adminAttempt = new RegisterRequest();
        adminAttempt.setFullName("Fake Admin");
        adminAttempt.setEmail("fakeadmin@example.com");
        adminAttempt.setPassword("StrongPass@123");
        adminAttempt.setAccountType("ADMIN");

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(adminAttempt)))
                .andExpect(status().isBadRequest());

        // 4. Login establishes session
        LoginRequest login = new LoginRequest();
        login.setEmail("rohan@example.com");
        login.setPassword("StrongPass@123");

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("rohan@example.com"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        // 5. Authenticated /me works
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Rohan Deshmukh"));

        // 6. Normal USER cannot access /api/admin/** or /api/owner/**
        mockMvc.perform(get("/api/admin/dashboard").session(session))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/owner/stations").session(session))
                .andExpect(status().isForbidden());

        // 7. Unauthenticated user gets 401 on protected endpoint
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // 8. ADMIN role can reach /admin/** security rule (404 since controller comes in Phase 10, not 403)
        mockMvc.perform(get("/api/admin/nonexistent").with(user("admin@evmap.demo").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }
}
