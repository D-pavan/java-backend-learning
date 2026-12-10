package com.userhub.users.repository.factory;

import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.repository.avatar.impl.InMemoryAvatarRepository;
import com.userhub.users.repository.avatar.impl.JdbcAvatarRepository;
import com.userhub.users.repository.user.impl.InMemoryUserRepository;
import com.userhub.users.repository.user.impl.JdbcUserRepository;
import com.userhub.users.support.database.H2Database;
import org.junit.jupiter.api.Test;

import java.time.Clock;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RepositoryFactoryTest {

    private final Clock clock = Clock.systemUTC();

    @Test
    void memoryNeedsNoDatabase() {
        assertInstanceOf(InMemoryUserRepository.class, RepositoryFactory.userRepository(RepositoryType.MEMORY, clock, null));
        assertInstanceOf(InMemoryAvatarRepository.class, RepositoryFactory.avatarRepository(RepositoryType.MEMORY, null));
    }

    @Test
    void jdbcUsesTheDatabase() {
        SqlRunner sql = new SqlRunner(H2Database.create());

        assertInstanceOf(JdbcUserRepository.class, RepositoryFactory.userRepository(RepositoryType.JDBC, clock, sql));
        assertInstanceOf(JdbcAvatarRepository.class, RepositoryFactory.avatarRepository(RepositoryType.JDBC, sql));
    }

    @Test
    void jdbcWithoutADatabaseFails() {
        assertThrows(NullPointerException.class, () -> RepositoryFactory.userRepository(RepositoryType.JDBC, clock, null));
    }
}
