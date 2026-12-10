package com.userhub.users.repository.avatar.impl;

import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.repository.avatar.AvatarRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryAvatarRepository implements AvatarRepository {

    private static final Logger log = LoggerFactory.getLogger(InMemoryAvatarRepository.class);

    private final Map<Long, AvatarImage> imagesById = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public AvatarInfo save(AvatarImage image, Instant uploadedAt) {
        long id = nextId.getAndIncrement();
        imagesById.put(id, image);
        log.debug("Stored avatar {}: {}", id, image);
        return new AvatarInfo(id, image.type(), image.size(), uploadedAt);
    }

    @Override
    public Optional<AvatarImage> findById(long avatarId) {
        return Optional.ofNullable(imagesById.get(avatarId));
    }

    @Override
    public boolean deleteById(long avatarId) {
        boolean removed = imagesById.remove(avatarId) != null;
        if (removed) {
            log.debug("Deleted avatar {}", avatarId);
        }
        return removed;
    }
}
