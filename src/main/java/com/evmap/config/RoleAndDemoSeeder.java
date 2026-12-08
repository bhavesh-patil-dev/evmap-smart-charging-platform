package com.evmap.config;

import com.evmap.entity.ExternalDataSource;
import com.evmap.entity.Role;
import com.evmap.entity.User;
import com.evmap.entity.enums.RoleName;
import com.evmap.entity.enums.UserStatus;
import com.evmap.repository.ExternalDataSourceRepository;
import com.evmap.repository.RoleRepository;
import com.evmap.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(1)
public class RoleAndDemoSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RoleAndDemoSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ExternalDataSourceRepository externalDataSourceRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${evmap.seed-demo-data:true}")
    private boolean seedDemoData;

    @Value("${evmap.demo-users.admin-password:DemoAdmin@123}")
    private String demoAdminPassword;

    @Value("${evmap.demo-users.owner-password:DemoOwner@123}")
    private String demoOwnerPassword;

    @Value("${evmap.demo-users.user-password:DemoUser@123}")
    private String demoUserPassword;

    public RoleAndDemoSeeder(RoleRepository roleRepository,
                             UserRepository userRepository,
                             ExternalDataSourceRepository externalDataSourceRepository,
                             PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.externalDataSourceRepository = externalDataSourceRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = ensureRole(RoleName.USER, "Standard EV driver account");
        Role ownerRole = ensureRole(RoleName.OWNER, "Charging station owner / operator account");
        Role adminRole = ensureRole(RoleName.ADMIN, "Platform administrator");

        ensureExternalSource(
                "OPEN_CHARGE_MAP",
                "Open Charge Map",
                "https://api.openchargemap.io/v3",
                "Station data sourced from Open Charge Map (openchargemap.org) under OCM data terms."
        );

        if (seedDemoData && userRepository.count() == 0) {
            createDemoUser("EVMap Demo Admin", "admin@evmap.demo", "+91-9000000001", demoAdminPassword, adminRole);
            createDemoUser("EVMap Demo Owner", "owner@evmap.demo", "+91-9000000002", demoOwnerPassword, ownerRole);
            createDemoUser("EVMap Demo Driver", "user@evmap.demo", "+91-9000000003", demoUserPassword, userRole);
            log.info("Seeded development DEMO user accounts (admin@evmap.demo, owner@evmap.demo, user@evmap.demo).");
        }
    }

    private Role ensureRole(RoleName roleName, String description) {
        return roleRepository.findByName(roleName)
                .orElseGet(() -> roleRepository.save(new Role(roleName, description)));
    }

    private void ensureExternalSource(String code, String name, String baseUrl, String attribution) {
        externalDataSourceRepository.findBySourceCode(code).orElseGet(() -> {
            ExternalDataSource src = new ExternalDataSource();
            src.setSourceCode(code);
            src.setName(name);
            src.setBaseUrl(baseUrl);
            src.setAttributionText(attribution);
            src.setActive(true);
            return externalDataSourceRepository.save(src);
        });
    }

    private void createDemoUser(String fullName, String email, String phone, String rawPassword, Role role) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        userRepository.save(user);
    }
}
