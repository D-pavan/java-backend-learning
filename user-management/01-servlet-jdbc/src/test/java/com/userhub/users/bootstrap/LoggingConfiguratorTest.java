package com.userhub.users.bootstrap;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.util.ContextInitializer;
import com.userhub.users.config.Profile;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingConfiguratorTest {

    private static final Logger log = LoggerFactory.getLogger("com.userhub.users.test");

    @AfterEach
    void restoreTestLogging() throws Exception {
        LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
        context.reset();
        new ContextInitializer(context).autoConfig();
    }

    @ParameterizedTest
    @EnumSource(Profile.class)
    void levelComesFromConfig(Profile profile, @TempDir Path logDir) {
        LoggingConfigurator.configure(profile, "test", "DEBUG", logDir.toString());
        assertTrue(log.isDebugEnabled());

        LoggingConfigurator.configure(profile, "test", "WARN", logDir.toString());
        assertFalse(log.isInfoEnabled());
    }

    @ParameterizedTest
    @EnumSource(Profile.class)
    void writesToFileInLogDir(Profile profile, @TempDir Path logDir) throws IOException {
        LoggingConfigurator.configure(profile, "test-app", "INFO", logDir.toString());
        log.info("hello file log");
        log.debug("not written at INFO");
        LoggingConfigurator.shutdown();

        Path file = logDir.resolve("test-app.log");
        assertTrue(Files.exists(file), "expected " + file);
        String content = Files.readString(file);
        assertTrue(content.contains("hello file log"), content);
        assertFalse(content.contains("not written at INFO"), content);
    }
}
