package com.userhub.users.bootstrap.seed;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.userhub.users.config.properties.AdminProperties;
import com.userhub.users.service.user.UserService;

class AdminSeederTest {

    private final UserService userService = mock(UserService.class);
    private final AdminProperties configured =
            new AdminProperties(false, "root@example.com", "secret123", "Root");

    @Test
    void createsTheAdminInAnEmptyTable() {
        when(userService.countUsers()).thenReturn(0L);

        new AdminSeeder(userService, configured).run(null);

        verify(userService).createInitialAdmin("Root", "root@example.com", "secret123");
    }

    @Test
    void doesNothingWhenUsersExist() {
        when(userService.countUsers()).thenReturn(3L);

        new AdminSeeder(userService, configured).run(null);

        verify(userService, never()).createInitialAdmin(any(), any(), any());
    }

    @Test
    void doesNothingWithoutAdminSettings() {
        when(userService.countUsers()).thenReturn(0L);

        new AdminSeeder(userService, new AdminProperties(false, "", "", "Administrator")).run(null);

        verify(userService, never()).createInitialAdmin(any(), any(), any());
    }
}
