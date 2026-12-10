package com.userhub.tools.envcheck.profile;

import com.userhub.tools.envcheck.env.KeyLookup;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ActiveProfileTest {

    @Test
    void configuredWins() {
        assertEquals("prod", ActiveProfile.resolve("PROD", new KeyLookup(Map.of("APP_PROFILE", "dev"), Map.of())));
    }

    @Test
    void environmentBeatsDotEnv() {
        assertEquals("prod", ActiveProfile.resolve(null, new KeyLookup(Map.of("APP_PROFILE", "prod"), Map.of("APP_PROFILE", "dev"))));
    }

    @Test
    void dotEnvThenDefault() {
        assertEquals("prod", ActiveProfile.resolve("", new KeyLookup(Map.of(), Map.of("APP_PROFILE", "prod"))));
        assertEquals("dev", ActiveProfile.resolve(null, new KeyLookup(Map.of(), Map.of())));
    }
}
