package com.userhub.users.bootstrap.seed;

import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.service.user.UserService;
import com.userhub.users.support.user.UserServiceFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DataSeederTest {

    private static final AdminAccount ADMIN = new AdminAccount(null, "admin@example.com", "change-me-123");

    private UserService userService;
    private DataSeeder seeder;

    @BeforeEach
    void setUp() {
        userService = UserServiceFixture.create().service;
        seeder = new DataSeeder(userService);
    }

    @Test
    void seedsAnAdminWithTheDefaultNameIntoAnEmptyStore() throws Exception {
        User admin = seeder.seedAdmin(ADMIN, true);

        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals(DataSeeder.DEFAULT_ADMIN_NAME, admin.getName());
        assertEquals(1, userService.countUsers());
    }

    @Test
    void skipsWhenUsersAlreadyExist() throws Exception {
        seeder.seedAdmin(ADMIN, true);

        assertNull(seeder.seedAdmin(new AdminAccount("Other", "other@example.com", "change-me-123"), true));
        assertEquals(1, userService.countUsers());
    }

    @Test
    void missingAdminIsAWarningInDevAndAnErrorInProd() throws Exception {
        AdminAccount none = new AdminAccount(null, null, null);

        assertNull(seeder.seedAdmin(none, false));
        assertThrows(IllegalStateException.class, () -> seeder.seedAdmin(none, true));
        assertEquals(0, userService.countUsers());
    }

    @Test
    void serviceRulesStillApplyToTheSeededAdmin() {
        assertThrows(WeakPasswordException.class,
                () -> seeder.seedAdmin(new AdminAccount("Boss", "boss@example.com", "short"), false));
    }

    @Test
    void accountToStringHidesThePassword() {
        assertFalse(ADMIN.toString().contains("change-me-123"));
    }
}
