package com.userhub.users.dto.user.response;

import java.time.Instant;

public record AvatarResponse(String url, String mediaType, int sizeBytes, Instant updatedAt) {
}
