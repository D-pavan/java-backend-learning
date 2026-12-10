package com.userhub.users.service.health;

import java.time.Instant;

public record HealthStatus(
        String status,
        String app,
        String profile,
        Instant startedAt,
        long uptimeSeconds,
        long users
) {
}
