package com.userhub.users.bootstrap.seed;

import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.user.User;
import com.userhub.users.service.user.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    static final String DEFAULT_ADMIN_NAME = "Administrator";

    private final UserService userService;

    public DataSeeder(UserService userService) {
        this.userService = userService;
    }

    public User seedAdmin(AdminAccount admin, boolean required)
            throws InvalidUserException, WeakPasswordException, DuplicateEmailException {
        long existing = userService.countUsers();
        if (existing > 0) {
            log.info("Admin seeding skipped: {} user(s) already exist", existing);
            return null;
        }
        if (!admin.isConfigured()) {
            if (required) {
                throw new IllegalStateException("No users exist and ADMIN_EMAIL / ADMIN_PASSWORD are not set");
            }
            log.warn("No users exist and ADMIN_EMAIL / ADMIN_PASSWORD are not set: nobody can log in");
            return null;
        }
        String name = admin.name() == null || admin.name().isBlank() ? DEFAULT_ADMIN_NAME : admin.name();
        return userService.createInitialAdmin(name, admin.email(), admin.password());
    }
}
