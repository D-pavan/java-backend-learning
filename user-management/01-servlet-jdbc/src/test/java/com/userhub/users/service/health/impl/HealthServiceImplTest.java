package com.userhub.users.service.health.impl;

import com.userhub.users.config.Profile;
import com.userhub.users.service.health.HealthService;
import com.userhub.users.service.health.HealthStatus;
import com.userhub.users.service.user.UserService;
import com.userhub.users.support.user.UserServiceFixture;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthServiceImplTest {

    private static final Instant STARTED = Instant.parse("2026-12-07T10:00:00Z");

    @Test
    void reportsUpWithUptimeFromClockAndUserCount() throws Exception {
        Clock now = Clock.fixed(STARTED.plusSeconds(90), ZoneOffset.UTC);
        UserService userService = UserServiceFixture.create(now).service;
        userService.createInitialAdmin("Ann", "ann@example.com", "change-me-123");
        HealthService service = new HealthServiceImpl("users-management", Profile.PROD, userService, now, STARTED);

        HealthStatus status = service.check();

        assertEquals("UP", status.status());
        assertEquals("users-management", status.app());
        assertEquals("prod", status.profile());
        assertEquals(STARTED, status.startedAt());
        assertEquals(90, status.uptimeSeconds());
        assertEquals(1, status.users());
    }
}
