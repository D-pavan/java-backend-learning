package com.userhub.users.repository.avatar.impl;

import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.repository.avatar.AvatarRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.SQLIntegrityConstraintViolationException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

public class JdbcAvatarRepository implements AvatarRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcAvatarRepository.class);

    private final SqlRunner sql;

    public JdbcAvatarRepository(SqlRunner sql) {
        this.sql = sql;
    }

    @Override
    public AvatarInfo save(AvatarImage image, Instant uploadedAt) {
        Instant time = uploadedAt.truncatedTo(ChronoUnit.MICROS);
        long id;
        try {
            id = sql.insertReturningId(
                    "INSERT INTO avatars (image_type, size_bytes, data, uploaded_at) VALUES (?, ?, ?, ?)", ps -> {
                        ps.setString(1, image.type().name());
                        ps.setInt(2, image.size());
                        ps.setBytes(3, image.data());
                        ps.setObject(4, LocalDateTime.ofInstant(time, ZoneOffset.UTC));
                    });
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalStateException("avatars has no unique or foreign key to break", e);
        }
        AvatarInfo info = new AvatarInfo(id, image.type(), image.size(), time);
        log.debug("Stored avatar {}: {}", id, image);
        return info;
    }

    @Override
    public Optional<AvatarImage> findById(long avatarId) {
        return sql.queryOne("SELECT image_type, data FROM avatars WHERE id = ?", ps -> ps.setLong(1, avatarId),
                row -> new AvatarImage(ImageType.valueOf(row.getString("image_type")), row.getBytes("data")));
    }

    @Override
    public boolean deleteById(long avatarId) {
        boolean removed = sql.update("DELETE FROM avatars WHERE id = ?", ps -> ps.setLong(1, avatarId)) > 0;
        if (removed) {
            log.debug("Deleted avatar {}", avatarId);
        }
        return removed;
    }
}
