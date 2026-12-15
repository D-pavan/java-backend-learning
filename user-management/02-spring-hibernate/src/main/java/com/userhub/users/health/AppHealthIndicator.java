package com.userhub.users.health;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import com.userhub.users.service.user.UserService;

/** The "app" part of /health. Goes DOWN (503) if users can't be counted. */
@Component
public class AppHealthIndicator extends AbstractHealthIndicator {

    private final UserService userService;
    private final Environment environment;
    private final Clock clock;
    private final Instant startedAt;

    public AppHealthIndicator(UserService userService, Environment environment, Clock clock) {
        super("App health check failed");
        this.userService = userService;
        this.environment = environment;
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        builder.up()
                .withDetail("app", environment.getProperty("spring.application.name", "users-management"))
                .withDetail("profile", String.join(",", environment.getActiveProfiles()))
                .withDetail("startedAt", startedAt.toString())
                .withDetail("uptimeSeconds", Duration.between(startedAt, clock.instant()).toSeconds())
                .withDetail("users", userService.countUsers());
    }
}
