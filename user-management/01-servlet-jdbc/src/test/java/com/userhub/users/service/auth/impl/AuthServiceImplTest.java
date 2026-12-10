package com.userhub.users.service.auth.impl;

import com.userhub.users.dto.auth.request.LoginRequest;
import com.userhub.users.dto.auth.request.RegisterRequest;
import com.userhub.users.dto.user.request.PatchUserRequest;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.auth.RegistrationDisabledException;
import com.userhub.users.model.user.Role;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.service.auth.AuthService;
import com.userhub.users.support.user.UserServiceFixture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.userhub.users.support.user.UserServiceFixture.PASSWORD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthServiceImplTest {

    private UserServiceFixture fixture;
    private AuthService auth;
    private CurrentUser admin;

    @BeforeEach
    void setUp() throws Exception {
        fixture = UserServiceFixture.create();
        auth = new AuthServiceImpl(fixture.service, true);
        admin = fixture.seedAdmin();
    }

    @Test
    void loginReturnsTheSessionUser() throws Exception {
        CurrentUser user = auth.login(new LoginRequest(" Admin@Example.com", PASSWORD));

        assertEquals(new CurrentUser(admin.id(), "admin@example.com", Role.ADMIN), user);
    }

    @Test
    void unknownEmailWrongPasswordAndInactiveAllFailTheSameWay() throws Exception {
        CurrentUser ann = fixture.createUser(admin, "ann@example.com", Role.USER);
        fixture.service.patchUser(admin, ann.id(), new PatchUserRequest(null, null, false));

        InvalidCredentialsException unknown = assertThrows(InvalidCredentialsException.class, () -> auth.login(new LoginRequest("nobody@example.com", PASSWORD)));
        InvalidCredentialsException wrong = assertThrows(InvalidCredentialsException.class, () -> auth.login(new LoginRequest("admin@example.com", "wrong-pass-1")));
        InvalidCredentialsException inactive = assertThrows(InvalidCredentialsException.class, () -> auth.login(new LoginRequest("ann@example.com", PASSWORD)));

        assertEquals(unknown.getMessage(), wrong.getMessage());
        assertEquals(unknown.getMessage(), inactive.getMessage());
    }

    @Test
    void registrationCanBeDisabled() throws Exception {
        assertEquals(Role.USER, auth.register(new RegisterRequest("Bob", "bob@example.com", PASSWORD)).getRole());

        AuthService closed = new AuthServiceImpl(fixture.service, false);
        assertThrows(RegistrationDisabledException.class,
                () -> closed.register(new RegisterRequest("Eve", "eve@example.com", PASSWORD)));
    }

    @Test
    void meReturnsTheFreshUserOrNotAuthenticated() throws Exception {
        CurrentUser ann = fixture.createUser(admin, "ann@example.com", Role.USER);

        assertEquals("ann@example.com", auth.me(ann).getEmail());

        fixture.service.deleteUser(admin, ann.id());
        assertThrows(NotAuthenticatedException.class, () -> auth.me(ann));
        assertThrows(NotAuthenticatedException.class, () -> auth.me(null));
    }
}
