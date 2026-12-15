package com.userhub.users.bootstrap.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import com.userhub.users.config.properties.AdminProperties;
import com.userhub.users.service.user.UserService;

/** Creates the first admin from ADMIN_EMAIL / ADMIN_PASSWORD when the users table is empty. */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserService userService;
    private final AdminProperties admin;

    public AdminSeeder(UserService userService, AdminProperties admin) {
        this.userService = userService;
        this.admin = admin;
    }

    @Override
    public void run(ApplicationArguments args) {
        long existing = userService.countUsers();
        if (existing > 0) {
            log.info("Admin seeding skipped: {} user(s) already exist", existing);
            return;
        }
        if (!admin.isConfigured()) {
            log.warn("No users exist and ADMIN_EMAIL / ADMIN_PASSWORD are not set: nobody can log in");
            return;
        }
        userService.createInitialAdmin(admin.name(), admin.email(), admin.password());
    }
}
