package com.userhub.users.repository.user.impl;

import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.impl.JdbcAvatarRepository;
import com.userhub.users.support.database.H2Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcUserRepositoryTest {

    private static final Instant T = Instant.parse("2026-12-10T10:00:00.123456789Z");

    private JdbcUserRepository repository;
    private JdbcAvatarRepository avatars;

    @BeforeEach
    void setUp() {
        DataSource dataSource = H2Database.create();
        repository = new JdbcUserRepository(new SqlRunner(dataSource), Clock.fixed(T, ZoneOffset.UTC));
        avatars = new JdbcAvatarRepository(new SqlRunner(dataSource));
    }

    private static User newUser(String email, Role role) {
        return User.builder().name("Ann").email(email).passwordHash("hash").role(role).build();
    }

    @Test
    void insertAssignsIdAndTimesAndReadsBackEqual() throws Exception {
        User stored = repository.insert(newUser("ann@example.com", Role.USER));

        assertEquals(1L, stored.getId());
        assertEquals(Instant.parse("2026-12-10T10:00:00.123456Z"), stored.getCreatedAt());
        User loaded = repository.findById(stored.getId()).orElseThrow();
        assertEquals("ann@example.com", loaded.getEmail());
        assertEquals(stored.getCreatedAt(), loaded.getCreatedAt());
        assertEquals(Role.USER, loaded.getRole());
        assertTrue(loaded.isActive());
        assertNull(loaded.getAvatar());
    }

    @Test
    void emailIsUniqueAndCaseInsensitive() throws Exception {
        repository.insert(newUser("ann@example.com", Role.USER));

        assertThrows(DuplicateEmailException.class, () -> repository.insert(newUser("ANN@Example.com", Role.USER)));
        assertTrue(repository.existsByEmail("Ann@Example.COM"));
        assertTrue(repository.findByEmail(" ANN@example.com ").isPresent());
    }

    @Test
    void updateChangesFieldsKeepsCreatedAtAndJoinsTheAvatarFacts() throws Exception {
        User stored = repository.insert(newUser("ann@example.com", Role.USER));
        AvatarInfo avatar = avatars.save(new AvatarImage(ImageType.PNG, new byte[1234]), T);

        User updated = repository.update(stored.toBuilder().name("Annie").role(Role.ADMIN).active(false)
                .avatar(avatar).build());

        assertEquals("Annie", updated.getName());
        assertEquals(Role.ADMIN, updated.getRole());
        assertFalse(updated.isActive());
        assertEquals(stored.getCreatedAt(), updated.getCreatedAt());
        assertEquals(new AvatarInfo(avatar.id(), ImageType.PNG, 1234, Instant.parse("2026-12-10T10:00:00.123456Z")),
                updated.getAvatar());
        assertEquals(avatar, repository.findAll().getFirst().getAvatar());

        assertNull(repository.update(updated.toBuilder().avatar(null).build()).getAvatar());
    }

    @Test
    void updateToATakenEmailOrAMissingIdFails() throws Exception {
        repository.insert(newUser("ann@example.com", Role.USER));
        User bob = repository.insert(newUser("bob@example.com", Role.USER));

        assertThrows(DuplicateEmailException.class, () -> repository.update(bob.toBuilder().email("ann@example.com").build()));
        assertThrows(UserNotFoundException.class, () -> repository.update(bob.toBuilder().id(99L).build()));
    }

    @Test
    void listsCountsAndDeletes() throws Exception {
        User ann = repository.insert(newUser("ann@example.com", Role.ADMIN));
        repository.insert(newUser("bob@example.com", Role.USER));

        assertEquals(List.of("ann@example.com", "bob@example.com"),
                repository.findAll().stream().map(User::getEmail).toList());
        assertEquals(2, repository.count());
        assertEquals(1, repository.countByRole(Role.ADMIN));

        repository.deleteById(ann.getId());
        assertTrue(repository.findById(ann.getId()).isEmpty());
        assertThrows(UserNotFoundException.class, () -> repository.deleteById(ann.getId()));
    }

    @Test
    void sqlInjectionIsJustText() throws Exception {
        User evil = repository.insert(newUser("evil@example.com", Role.USER).toBuilder()
                .name("x'); DROP TABLE users; --").build());

        assertEquals("x'); DROP TABLE users; --", repository.getById(evil.getId()).getName());
        assertEquals(1, repository.count());
    }
}
