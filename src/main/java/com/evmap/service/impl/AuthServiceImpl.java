package com.evmap.service.impl;

import com.evmap.dto.auth.*;
import com.evmap.entity.Role;
import com.evmap.entity.User;
import com.evmap.entity.enums.RoleName;
import com.evmap.entity.enums.UserStatus;
import com.evmap.exception.BadRequestException;
import com.evmap.exception.ConflictException;
import com.evmap.exception.ResourceNotFoundException;
import com.evmap.repository.RoleRepository;
import com.evmap.repository.UserRepository;
import com.evmap.service.AuthService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public AuthUserResponse register(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email address already exists.");
        }

        RoleName targetRole = RoleName.USER;
        if (request.getAccountType() != null && !request.getAccountType().isBlank()) {
            String requested = request.getAccountType().trim().toUpperCase();
            if ("ADMIN".equals(requested)) {
                throw new BadRequestException("Administrator accounts cannot be self-registered.");
            } else if ("OWNER".equals(requested)) {
                targetRole = RoleName.OWNER;
            } else if (!"USER".equals(requested)) {
                throw new BadRequestException("Invalid account type. Allowed values: USER or OWNER.");
            }
        }

        final RoleName finalRole = targetRole;
        Role role = roleRepository.findByName(finalRole)
                .orElseThrow(() -> new ResourceNotFoundException("Configured role not found: " + finalRole));

        User user = new User();
        user.setFullName(request.getFullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);

        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        return toResponse(user);
    }

    @Override
    @Transactional
    public AuthUserResponse updateProfile(Long userId, ProfileUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        return toResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public void changePassword(Long userId, PasswordChangeRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must be different from your current password.");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    public static AuthUserResponse toResponse(User user) {
        AuthUserResponse res = new AuthUserResponse();
        res.setId(user.getId());
        res.setFullName(user.getFullName());
        res.setEmail(user.getEmail());
        res.setPhone(user.getPhone());
        res.setRole(user.getRole().getName().name());
        res.setStatus(user.getStatus().name());
        res.setCreatedAt(user.getCreatedAt());
        return res;
    }
}
