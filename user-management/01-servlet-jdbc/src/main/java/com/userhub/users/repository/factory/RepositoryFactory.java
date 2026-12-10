package com.userhub.users.repository.factory;

import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.repository.avatar.AvatarRepository;
import com.userhub.users.repository.avatar.impl.InMemoryAvatarRepository;
import com.userhub.users.repository.avatar.impl.JdbcAvatarRepository;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.repository.user.impl.InMemoryUserRepository;
import com.userhub.users.repository.user.impl.JdbcUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.Objects;

public final class RepositoryFactory {

    private static final Logger log = LoggerFactory.getLogger(RepositoryFactory.class);

    private RepositoryFactory() {
    }

    public static UserRepository userRepository(RepositoryType type, Clock clock, SqlRunner sql) {
        UserRepository repository = switch (type) {
            case JDBC -> new JdbcUserRepository(requireSql(sql), clock);
            case MEMORY -> new InMemoryUserRepository(clock);
        };
        log.info("User repository: {}", repository.getClass().getSimpleName());
        return repository;
    }

    public static AvatarRepository avatarRepository(RepositoryType type, SqlRunner sql) {
        AvatarRepository repository = switch (type) {
            case JDBC -> new JdbcAvatarRepository(requireSql(sql));
            case MEMORY -> new InMemoryAvatarRepository();
        };
        log.info("Avatar repository: {}", repository.getClass().getSimpleName());
        return repository;
    }

    private static SqlRunner requireSql(SqlRunner sql) {
        return Objects.requireNonNull(sql, "repository.type=jdbc needs a database connection");
    }
}
