package com.userhub.users.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvLoaderTest {

    @Test
    void parsesKeysValuesCommentsAndQuotes() {
        Map<String, String> env = EnvLoader.parse(List.of(
                "# a comment",
                "",
                "SERVER_PORT=8080",
                "  LOG_DIR = ./logs  ",
                "export APP_PROFILE=prod",
                "REPOSITORY_TYPE=memory # inline comment",
                "QUOTED=\"a # not a comment\"",
                "SINGLE='x y'",
                "EMPTY=",
                "URL=jdbc:h2:mem:test;MODE=PostgreSQL"
        ), "test");

        assertEquals("8080", env.get("SERVER_PORT"));
        assertEquals("./logs", env.get("LOG_DIR"));
        assertEquals("prod", env.get("APP_PROFILE"));
        assertEquals("memory", env.get("REPOSITORY_TYPE"));
        assertEquals("a # not a comment", env.get("QUOTED"));
        assertEquals("x y", env.get("SINGLE"));
        assertEquals("", env.get("EMPTY"));
        assertEquals("jdbc:h2:mem:test;MODE=PostgreSQL", env.get("URL"));
    }

    @Test
    void laterDuplicateWins() {
        Map<String, String> env = EnvLoader.parse(List.of("A=1", "A=2"), "test");
        assertEquals("2", env.get("A"));
    }

    @Test
    void invalidLineFailsWithLineNumber() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> EnvLoader.parse(List.of("A=1", "NOT_A_PAIR"), ".env"));
        assertTrue(e.getMessage().contains(".env:2"), e.getMessage());
    }

    @Test
    void missingFileGivesEmptyMap(@TempDir Path dir) {
        assertTrue(EnvLoader.load(dir.resolve(".env")).isEmpty());
    }

    @Test
    void loadsRealFile(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(".env");
        Files.writeString(file, "SERVER_PORT=9999\n");
        assertEquals("9999", EnvLoader.load(file).get("SERVER_PORT"));
    }
}
