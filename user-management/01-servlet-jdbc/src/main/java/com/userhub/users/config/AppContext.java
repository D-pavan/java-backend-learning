package com.userhub.users.config;

import com.userhub.users.constants.AppConstants;
import com.userhub.users.database.datasource.DataSourceFactory;
import com.userhub.users.database.jdbc.SqlRunner;
import com.userhub.users.database.schema.SchemaInitializer;
import com.userhub.users.repository.avatar.AvatarRepository;
import com.userhub.users.repository.factory.RepositoryFactory;
import com.userhub.users.repository.factory.RepositoryType;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.access.AccessPolicy;
import com.userhub.users.security.access.impl.RoleBasedAccessPolicy;
import com.userhub.users.security.password.PasswordHasher;
import com.userhub.users.security.password.impl.Pbkdf2PasswordHasher;
import com.userhub.users.service.auth.AuthService;
import com.userhub.users.service.auth.impl.AuthServiceImpl;
import com.userhub.users.service.health.HealthService;
import com.userhub.users.service.health.impl.HealthServiceImpl;
import com.userhub.users.service.user.UserService;
import com.userhub.users.service.user.impl.UserServiceImpl;
import com.userhub.users.validation.avatar.AvatarValidator;
import com.userhub.users.validation.password.PasswordPolicyValidator;
import com.userhub.users.validation.user.UserValidator;
import com.zaxxer.hikari.HikariDataSource;

import java.time.Clock;
import java.time.Instant;

public final class AppContext implements AutoCloseable {

    private final AppConfig config;
    private final Clock clock;
    private final UserService userService;
    private final AuthService authService;
    private final HealthService healthService;
    private final HikariDataSource dataSource;

    public AppContext(AppConfig config, Clock clock) {
        this.config = config;
        this.clock = clock;
        Instant startedAt = clock.instant();

        RepositoryType repositoryType = RepositoryType.from(config.require("repository.type"));
        this.dataSource = repositoryType == RepositoryType.JDBC ? DataSourceFactory.create(config) : null;
        SqlRunner sql = null;
        if (dataSource != null) {
            SchemaInitializer.run(dataSource);
            sql = new SqlRunner(dataSource);
        }

        UserRepository userRepository = RepositoryFactory.userRepository(repositoryType, clock, sql);
        AvatarRepository avatarRepository = RepositoryFactory.avatarRepository(repositoryType, sql);

        PasswordHasher passwordHasher = new Pbkdf2PasswordHasher(AppConstants.PasswordHash.ITERATIONS);
        UserValidator userValidator = new UserValidator();
        PasswordPolicyValidator passwordValidator = new PasswordPolicyValidator(config.getInt("password.min.length"));
        AccessPolicy accessPolicy = new RoleBasedAccessPolicy();

        this.userService = new UserServiceImpl(userRepository, avatarRepository, passwordHasher, userValidator,
                passwordValidator, new AvatarValidator(), accessPolicy, clock);
        this.authService = new AuthServiceImpl(userService, config.getBoolean("self.registration.enabled"));
        this.healthService = new HealthServiceImpl(
                config.require("app.name"), config.getProfile(), userService, clock, startedAt);
    }

    public AppConfig config() {
        return config;
    }

    public Clock clock() {
        return clock;
    }

    public UserService userService() {
        return userService;
    }

    public AuthService authService() {
        return authService;
    }

    public HealthService healthService() {
        return healthService;
    }

    @Override
    public void close() {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}
