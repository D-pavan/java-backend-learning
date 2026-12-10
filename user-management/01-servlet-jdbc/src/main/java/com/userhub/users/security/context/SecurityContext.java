package com.userhub.users.security.context;

import com.userhub.users.exception.auth.NotAuthenticatedException;

import java.util.Optional;

public final class SecurityContext {

    private static final ThreadLocal<CurrentUser> CURRENT = new ThreadLocal<>();

    private SecurityContext() {
    }

    public static void set(CurrentUser user) {
        if (user == null) {
            throw new IllegalArgumentException("use clear() to remove the current user");
        }
        CURRENT.set(user);
    }

    public static Optional<CurrentUser> get() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static CurrentUser require() throws NotAuthenticatedException {
        CurrentUser user = CURRENT.get();
        if (user == null) {
            throw new NotAuthenticatedException();
        }
        return user;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
