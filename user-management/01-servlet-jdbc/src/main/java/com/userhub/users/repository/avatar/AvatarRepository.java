package com.userhub.users.repository.avatar;

import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.user.AvatarInfo;

import java.time.Instant;
import java.util.Optional;

public interface AvatarRepository {

    AvatarInfo save(AvatarImage image, Instant uploadedAt);

    Optional<AvatarImage> findById(long avatarId);

    boolean deleteById(long avatarId);
}
