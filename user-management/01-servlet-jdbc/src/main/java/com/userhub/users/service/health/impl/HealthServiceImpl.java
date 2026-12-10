package com.userhub.users.service.health.impl;

import com.userhub.users.config.Profile;
import com.userhub.users.service.health.HealthService;
import com.userhub.users.service.health.HealthStatus;
import com.userhub.users.service.user.UserService;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

public class HealthServiceImpl implements HealthService {

    private final String appName;
    private final Profile profile;
    private final UserService userService;
    private final Clock clock;
    private final Instant startedAt;

    public HealthServiceImpl(String appName, Profile profile, UserService userService, Clock clock, Instant startedAt) {
        this.appName = appName;
        this.profile = profile;
        this.userService = userService;
        this.clock = clock;
        this.startedAt = startedAt;
    }

    @Override
    public HealthStatus check() {
        long uptime = Duration.between(startedAt, clock.instant()).toSeconds();
        return new HealthStatus("UP", appName, profile.id(), startedAt, uptime, userService.countUsers());
    }
}
