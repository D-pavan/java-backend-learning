package com.userhub.tools.envcheck.env;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DotEnvReaderTest {

    @Test
    void readsTheAppsFormat() {
        Map<String, String> env = DotEnvReader.parse(List.of(
                "# comment",
                "",
                "APP_PROFILE=prod",
                "export LOG_DIR = /var/log/app  # inline comment",
                "ADMIN_PASSWORD=\"a # b\"",
                "EMPTY=",
                "not a pair",
                "APP_PROFILE=dev"));

        assertEquals(Map.of("APP_PROFILE", "dev", "LOG_DIR", "/var/log/app", "ADMIN_PASSWORD", "a # b", "EMPTY", ""), env);
    }

    @Test
    void missingFileIsEmpty() throws Exception {
        assertEquals(Map.of(), DotEnvReader.read(Path.of("does-not-exist/.env")));
    }
}
