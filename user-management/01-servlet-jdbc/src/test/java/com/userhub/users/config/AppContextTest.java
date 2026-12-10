package com.userhub.users.config;

import com.userhub.users.exception.user.WeakPasswordException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppContextTest {

    private static final String NINE_CHARS = "abcdefg12";

    @Test
    void wiresEverythingForDev() throws Exception {
        AppContext context = new AppContext(AppConfig.create(Map.of("REPOSITORY_TYPE", "memory"), Map.of()), Clock.systemUTC());

        assertNotNull(context.userService().createInitialAdmin("Boss", "boss@example.com", NINE_CHARS));
        assertEquals(1, context.healthService().check().users());
    }

    @Test
    void prodUsesItsOwnPasswordMinimum() {
        AppContext context = new AppContext(AppConfig.create(Map.of("APP_PROFILE", "prod", "REPOSITORY_TYPE", "memory"), Map.of()), Clock.systemUTC());

        assertThrows(WeakPasswordException.class,
                () -> context.userService().createInitialAdmin("Boss", "boss@example.com", NINE_CHARS));
    }
}
