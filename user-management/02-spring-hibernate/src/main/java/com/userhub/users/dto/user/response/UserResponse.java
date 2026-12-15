package com.userhub.users.dto.user.response;

import com.userhub.users.model.user.Role;

import java.time.Instant;

public record UserResponse(
        long id,
        String name,
        String email,
        Role role,
        boolean active,
        Instant createdAt,
        Instant updatedAt,
        AvatarResponse avatar
) {
}
