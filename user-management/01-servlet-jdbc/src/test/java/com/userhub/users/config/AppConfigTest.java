package com.userhub.users.config;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AppConfigTest {

    @Test
    void defaultsToDevAndReadsProfileFile() {
        AppConfig config = AppConfig.create(Map.of(), Map.of());

        assertEquals(Profile.DEV, config.getProfile());
        assertEquals("jdbc", config.require("repository.type"));
        assertEquals("INFO", config.require("log.level"));
        assertEquals("true", config.require("self.registration.enabled"));
    }

    @Test
    void relativePathsInDotEnvResolveAgainstTheDotEnvFolder() {
        Path envFile = Path.of("/projects/app/.env");

        assertEquals(Path.of("/projects/app/logs"),
                AppConfig.create(Map.of(), Map.of("LOG_DIR", "./logs"), envFile).getPath("log.dir"));
        assertEquals(Path.of("/var/log/app"),
                AppConfig.create(Map.of(), Map.of("LOG_DIR", "/var/log/app"), envFile).getPath("log.dir"));
        assertEquals(Path.of("./logs"),
                AppConfig.create(Map.of("LOG_DIR", "./logs"), Map.of(), envFile).getPath("log.dir"));
        assertEquals(Path.of("./logs"),
                AppConfig.create(Map.of(), Map.of(), envFile).getPath("log.dir"));
    }

    @Test
    void devLogLevelComesFromDotEnv() {
        AppConfig config = AppConfig.create(Map.of(), Map.of("LOG_LEVEL", "DEBUG"));

        assertEquals("DEBUG", config.require("log.level"));
        assertEquals(".env LOG_LEVEL", config.sourceOf("log.level"));
    }

    @Test
    void prodProfileOverridesBaseProperties() {
        AppConfig config = AppConfig.create(Map.of(), Map.of("APP_PROFILE", "prod"));

        assertEquals(Profile.PROD, config.getProfile());
        assertTrue(config.getBoolean("session.cookie.secure"));
        assertFalse(config.getBoolean("self.registration.enabled"));
        assertEquals(15, config.getInt("session.timeout.minutes"));
    }

    @Test
    void precedenceIsEnvThenDotEnvThenProperties() {
        String key = "session.timeout.minutes";
        assertEquals("properties " + key, AppConfig.create(Map.of(), Map.of()).sourceOf(key));

        AppConfig onlyDotEnv = AppConfig.create(Map.of(), Map.of("SESSION_TIMEOUT_MINUTES", "45"));
        assertEquals(45, onlyDotEnv.getInt(key));
        assertEquals(".env SESSION_TIMEOUT_MINUTES", onlyDotEnv.sourceOf(key));

        AppConfig both = AppConfig.create(Map.of("SESSION_TIMEOUT_MINUTES", "60"), Map.of("SESSION_TIMEOUT_MINUTES", "45"));
        assertEquals(60, both.getInt(key));
        assertEquals("env var SESSION_TIMEOUT_MINUTES", both.sourceOf(key));
    }

    @Test
    void realEnvProfileBeatsDotEnvProfile() {
        AppConfig config = AppConfig.create(Map.of("APP_PROFILE", "prod"), Map.of("APP_PROFILE", "dev"));
        assertEquals(Profile.PROD, config.getProfile());
    }

    @Test
    void emptyValueDoesNotHideDefault() {
        AppConfig config = AppConfig.create(Map.of(), Map.of("SESSION_TIMEOUT_MINUTES", ""));
        assertEquals(30, config.getInt("session.timeout.minutes"));
    }

    @Test
    void missingAndInvalidValuesFailClearly() {
        AppConfig config = AppConfig.create(Map.of("SESSION_TIMEOUT_MINUTES", "abc", "SESSION_COOKIE_SECURE", "ture"), Map.of());

        assertTrue(config.find("does.not.exist").isEmpty());
        assertEquals("fallback", config.getString("does.not.exist", "fallback"));
        assertThrows(IllegalStateException.class, () -> config.require("does.not.exist"));
        assertThrows(IllegalStateException.class, () -> config.getInt("session.timeout.minutes"));
        assertThrows(IllegalStateException.class, () -> config.getBoolean("session.cookie.secure"));
    }

    @Test
    void envFileLocation() {
        assertEquals(Path.of(".env"), AppConfig.resolveEnvFile(Map.of(), null));
        assertEquals(Path.of("/opt/app/.env"), AppConfig.resolveEnvFile(Map.of(), "/opt/app/.env"));
        assertEquals(Path.of("/etc/users.env"),
                AppConfig.resolveEnvFile(Map.of("ENV_FILE", "/etc/users.env"), "/opt/app/.env"));
    }

    @Test
    void convertsPropertyKeyToEnvKey() {
        assertEquals("SERVER_PORT", AppConfig.toEnvKey("server.port"));
        assertEquals("SELF_REGISTRATION_ENABLED", AppConfig.toEnvKey("self.registration-enabled"));
    }
}
