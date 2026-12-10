package com.userhub.users.config;

import java.util.Arrays;
import java.util.Locale;

public enum Profile {
    DEV,
    PROD;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Profile from(String value) {
        if (value == null || value.isBlank()) {
            return DEV;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(p -> p.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown profile '" + value + "'. Allowed: " + Arrays.toString(values())));
    }
}
