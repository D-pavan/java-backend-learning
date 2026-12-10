package com.userhub.users.model.user;

import com.userhub.users.model.avatar.ImageType;

import java.time.Instant;

public record AvatarInfo(long id, ImageType type, int sizeBytes, Instant uploadedAt) {
}
