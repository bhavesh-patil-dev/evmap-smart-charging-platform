package com.evmap.service;

import com.evmap.dto.auth.*;

public interface AuthService {
    AuthUserResponse register(RegisterRequest request);
    AuthUserResponse getCurrentUser(Long userId);
    AuthUserResponse updateProfile(Long userId, ProfileUpdateRequest request);
    void changePassword(Long userId, PasswordChangeRequest request);
}
