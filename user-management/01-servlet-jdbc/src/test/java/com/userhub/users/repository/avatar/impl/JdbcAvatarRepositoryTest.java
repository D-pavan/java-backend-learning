package com.userhub.users.repository.avatar.impl;

import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.AvatarInfo;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.impl.JdbcUserRepository;
import com.userhub.users.support.database.H2Database;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.time.Clock;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JdbcAvatarRepositoryTest {

    private static final Instant T = Instant.parse("2026-12-10T10:00:00.123456789Z");

    private JdbcUserRepository users;
    private JdbcAvatarRepository avatars;

    @BeforeEach
    void setUp() {
        DataSource dataSource = H2Database.create();
        users = new JdbcUserRepository(new SqlRunner(dataSource), Clock.systemUTC());
        avatars = new JdbcAvatarRepository(new SqlRunner(dataSource));
    }

    @Test
    void saveReturnsFactsWithANewIdEachTimeAndReadsBackTheBytes() {
        AvatarInfo first = avatars.save(new AvatarImage(ImageType.PNG, new byte[] {1, 2, 3}), T);
        AvatarInfo second = avatars.save(new AvatarImage(ImageType.JPEG, new byte[] {4, 5}), T);

        assertNotEquals(first.id(), second.id());
        assertEquals(new AvatarInfo(first.id(), ImageType.PNG, 3, Instant.parse("2026-12-10T10:00:00.123456Z")), first);
        AvatarImage loaded = avatars.findById(second.id()).orElseThrow();
        assertEquals(ImageType.JPEG, loaded.type());
        assertArrayEquals(new byte[] {4, 5}, loaded.data());
    }

    @Test
    void deleteById() {
        AvatarInfo saved = avatars.save(new AvatarImage(ImageType.PNG, new byte[] {1}), T);

        assertTrue(avatars.deleteById(saved.id()));
        assertFalse(avatars.deleteById(saved.id()));
        assertTrue(avatars.findById(saved.id()).isEmpty());
    }

    @Test
    void deletingTheAvatarRowClearsTheUsersReference() throws Exception {
        AvatarInfo saved = avatars.save(new AvatarImage(ImageType.PNG, new byte[] {1}), T);
        User ann = users.insert(User.builder().name("Ann").email("ann@example.com").passwordHash("h").role(Role.USER)
                .avatar(saved).build());

        avatars.deleteById(saved.id());

        assertNull(users.getById(ann.getId()).getAvatar());
    }
}
