package com.userhub.users.repository.user.impl;

import com.userhub.users.database.jdbc.RowMapper;
import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class JdbcUserRepository implements UserRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcUserRepository.class);

    private static final String SELECT_USERS = """
            SELECT u.id, u.name, u.email, u.password_hash, u.role, u.active, u.created_at, u.updated_at,
                   u.avatar_id, a.image_type AS avatar_type, a.size_bytes AS avatar_size, a.uploaded_at AS avatar_uploaded_at
            FROM users u
            LEFT JOIN avatars a ON a.id = u.avatar_id
            """;

    private final SqlRunner sql;
    private final Clock clock;

    public JdbcUserRepository(SqlRunner sql, Clock clock) {
        this.sql = sql;
        this.clock = clock;
    }

    @Override
    public User insert(User user) throws DuplicateEmailException {
        if (user.getId() != null) {
            throw new IllegalArgumentException("insert() needs a user without id, got " + user.getId());
        }
        Instant now = now();
        try {
            long id = sql.insertReturningId("""
                    INSERT INTO users (name, email, password_hash, role, active, created_at, updated_at, avatar_id)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)""", ps -> {
                bindFields(ps, user);
                ps.setObject(6, utc(now));
                ps.setObject(7, utc(now));
                bindAvatarId(ps, 8, user.getAvatar());
            });
            User stored = user.toBuilder().id(id).createdAt(now).updatedAt(now).build();
            log.debug("Inserted {}", stored);
            return stored;
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateEmailException(user.getEmail());
        }
    }

    @Override
    public User update(User user) throws DuplicateEmailException, UserNotFoundException {
        if (user.getId() == null) {
            throw new IllegalArgumentException("update() needs a user with an id");
        }
        int changed;
        try {
            changed = sql.updateChecked("""
                    UPDATE users SET name = ?, email = ?, password_hash = ?, role = ?, active = ?, updated_at = ?,
                                     avatar_id = ?
                    WHERE id = ?""", ps -> {
                bindFields(ps, user);
                ps.setObject(6, utc(now()));
                bindAvatarId(ps, 7, user.getAvatar());
                ps.setLong(8, user.getId());
            });
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new DuplicateEmailException(user.getEmail());
        }
        if (changed == 0) {
            throw new UserNotFoundException(user.getId());
        }
        User stored = getById(user.getId());
        log.debug("Updated {}", stored);
        return stored;
    }

    @Override
    public Optional<User> findById(long id) {
        return sql.queryOne(SELECT_USERS + "WHERE u.id = ?", ps -> ps.setLong(1, id), USER);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return sql.queryOne(SELECT_USERS + "WHERE u.email = ?",
                ps -> ps.setString(1, emailKey(email)), USER);
    }

    @Override
    public List<User> findAll() {
        return sql.query(SELECT_USERS + "ORDER BY u.id", ps -> { }, USER);
    }

    @Override
    public boolean existsByEmail(String email) {
        return sql.queryLong("SELECT COUNT(*) FROM users WHERE email = ?", ps -> ps.setString(1, emailKey(email))) > 0;
    }

    @Override
    public void deleteById(long id) throws UserNotFoundException {
        if (sql.update("DELETE FROM users WHERE id = ?", ps -> ps.setLong(1, id)) == 0) {
            throw new UserNotFoundException(id);
        }
        log.debug("Deleted user {}", id);
    }

    @Override
    public long count() {
        return sql.queryLong("SELECT COUNT(*) FROM users", ps -> { });
    }

    @Override
    public long countByRole(Role role) {
        return sql.queryLong("SELECT COUNT(*) FROM users WHERE role = ?", ps -> ps.setString(1, role.name()));
    }

    private static final RowMapper<User> USER = row -> User.builder()
            .id(row.getLong("id"))
            .name(row.getString("name"))
            .email(row.getString("email"))
            .passwordHash(row.getString("password_hash"))
            .role(Role.valueOf(row.getString("role")))
            .active(row.getBoolean("active"))
            .createdAt(instant(row, "created_at"))
            .updatedAt(instant(row, "updated_at"))
            .avatar(avatar(row))
            .build();

    private static AvatarInfo avatar(ResultSet row) throws SQLException {
        long id = row.getLong("avatar_id");
        if (row.wasNull()) {
            return null;
        }
        return new AvatarInfo(id, ImageType.valueOf(row.getString("avatar_type")), row.getInt("avatar_size"),
                instant(row, "avatar_uploaded_at"));
    }

    private static void bindFields(PreparedStatement ps, User user) throws SQLException {
        ps.setString(1, user.getName());
        ps.setString(2, emailKey(user.getEmail()));
        ps.setString(3, user.getPasswordHash());
        ps.setString(4, user.getRole().name());
        ps.setBoolean(5, user.isActive());
    }

    private static void bindAvatarId(PreparedStatement ps, int index, AvatarInfo avatar) throws SQLException {
        if (avatar == null) {
            ps.setNull(index, Types.BIGINT);
        } else {
            ps.setLong(index, avatar.id());
        }
    }

    private Instant now() {
        // DATETIME(6) keeps microseconds; truncate so stored and returned values match.
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private static LocalDateTime utc(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    private static Instant instant(ResultSet row, String column) throws SQLException {
        LocalDateTime value = row.getObject(column, LocalDateTime.class);
        return value == null ? null : value.toInstant(ZoneOffset.UTC);
    }

    private static String emailKey(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
