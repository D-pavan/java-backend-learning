package com.userhub.users.bootstrap;

import com.userhub.users.bootstrap.seed.AdminAccount;
import com.userhub.users.bootstrap.seed.DataSeeder;
import com.userhub.users.config.AppConfig;
import com.userhub.users.config.AppContext;
import com.userhub.users.config.Profile;
import com.userhub.users.exception.base.AppException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.time.Clock;
import java.util.List;

public final class AppBootstrap {

    private static final Logger log = LoggerFactory.getLogger(AppBootstrap.class);

    private static final List<String> LOGGED_KEYS = List.of(
            "log.level", "log.dir", "repository.type",
            "session.timeout.minutes", "session.cookie.secure", "self.registration.enabled",
            "password.min.length");

    private AppContext context;
    private long startedAt;

    public AppBootstrap start() {
        long t0 = System.currentTimeMillis();

        AppConfig config = AppConfig.get();
        String appName = config.require("app.name");
        LoggingConfigurator.configure(config.getProfile(), appName,
                config.require("log.level"), config.getPath("log.dir").toString());

        log.info("Starting {} with profile {} (Java {}, pid {})",
                appName, config.getProfile(), Runtime.version(), ProcessHandle.current().pid());
        log.info(".env file: {} ({})", AppConfig.envFile().toAbsolutePath(),
                Files.isRegularFile(AppConfig.envFile()) ? "loaded" : "not found, using env vars and properties only");
        log.info("Log files: {}", config.getPath("log.dir").toAbsolutePath());
        LOGGED_KEYS.forEach(key -> log.debug("config {} = {} ({})", key, config.getString(key, "-"), config.sourceOf(key)));

        try {
            context = new AppContext(config, Clock.systemUTC());
            seedAdmin(config);
        } catch (RuntimeException e) {
            log.error("Startup failed: {}", e.getMessage());
            if (context != null) {
                context.close();
                context = null;
            }
            LoggingConfigurator.shutdown();
            throw e;
        }

        startedAt = System.currentTimeMillis();
        log.info("Started in {} ms", startedAt - t0);
        return this;
    }

    private void seedAdmin(AppConfig config) {
        AdminAccount admin = new AdminAccount(
                config.find("admin.name").orElse(null),
                config.find("admin.email").orElse(null),
                config.find("admin.password").orElse(null));
        DataSeeder seeder = new DataSeeder(context.userService());
        try {
            seeder.seedAdmin(admin, config.getProfile() == Profile.PROD);
        } catch (AppException e) {
            throw new IllegalStateException("Admin seeding failed (check ADMIN_NAME / ADMIN_EMAIL / ADMIN_PASSWORD): "
                    + e.getMessage(), e);
        }
    }

    public void stop() {
        if (context == null) {
            return;
        }
        log.info("Stopping after {} s", (System.currentTimeMillis() - startedAt) / 1000);
        context.close();
        LoggingConfigurator.shutdown();
    }

    public AppContext context() {
        return context;
    }
}
