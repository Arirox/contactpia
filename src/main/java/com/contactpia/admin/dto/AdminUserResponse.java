package com.contactpia.admin.dto;

import com.contactpia.user.User;

import java.time.Instant;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String email,
        String displayName,
        String role,
        boolean enabled,
        Instant lockedUntil,
        Instant createdAt
) {
    public static AdminUserResponse from(User user) {
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole().name(),
                user.isEnabled(),
                user.getLockedUntil(),
                user.getCreatedAt());
    }
}
