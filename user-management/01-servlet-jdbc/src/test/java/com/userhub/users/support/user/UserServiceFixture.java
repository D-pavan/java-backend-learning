package com.userhub.users.support.user;

import com.userhub.users.dto.user.request.CreateUserRequest;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.impl.InMemoryAvatarRepository;
import com.userhub.users.repository.user.impl.InMemoryUserRepository;
import com.userhub.users.security.access.impl.RoleBasedAccessPolicy;
import com.userhub.users.security.context.CurrentUser;
import com.userhub.users.security.password.PasswordHasher;
import com.userhub.users.security.password.impl.Pbkdf2PasswordHasher;
import com.userhub.users.service.user.UserService;
import com.userhub.users.service.user.impl.UserServiceImpl;
import com.userhub.users.validation.avatar.AvatarValidator;
import com.userhub.users.validation.password.PasswordPolicyValidator;
import com.userhub.users.validation.user.UserValidator;

import java.time.Clock;

public final class UserServiceFixture {

    public static final int FAST_ITERATIONS = 1_000;
    public static final String PASSWORD = "change-me-123";

    public final PasswordHasher hasher = new Pbkdf2PasswordHasher(FAST_ITERATIONS);
    public final InMemoryAvatarRepository avatars = new InMemoryAvatarRepository();
    public final UserService service;

    private UserServiceFixture(Clock clock) {
        this.service = new UserServiceImpl(new InMemoryUserRepository(clock), avatars, hasher, new UserValidator(),
                new PasswordPolicyValidator(8), new AvatarValidator(), new RoleBasedAccessPolicy(), clock);
    }

    public static UserServiceFixture create() {
        return create(Clock.systemUTC());
    }

    public static UserServiceFixture create(Clock clock) {
        return new UserServiceFixture(clock);
    }

    public CurrentUser seedAdmin() throws Exception {
        return CurrentUser.from(service.createInitialAdmin("Admin", "admin@example.com", PASSWORD));
    }

    public CurrentUser createUser(CurrentUser admin, String email, Role role) throws Exception {
        User user = service.createUser(admin, new CreateUserRequest("Name", email, PASSWORD, role));
        return CurrentUser.from(user);
    }
}
