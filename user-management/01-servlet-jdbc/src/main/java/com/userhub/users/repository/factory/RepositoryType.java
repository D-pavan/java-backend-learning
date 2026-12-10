package com.userhub.users.repository.factory;

import java.util.Arrays;
import java.util.Locale;

public enum RepositoryType {

    JDBC,
    MEMORY;

    public static RepositoryType from(String value) {
        String normalized = value == null ? "" : value.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(type -> type.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown repository.type '" + value
                        + "'. Allowed: " + Arrays.toString(values()).toLowerCase(Locale.ROOT)));
    }
}
