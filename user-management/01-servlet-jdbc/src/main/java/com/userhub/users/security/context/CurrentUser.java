package com.userhub.users.security.context;

import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

import java.io.Serial;
import java.io.Serializable;

public record CurrentUser(long id, String email, Role role) implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static CurrentUser from(User user) {
        if (user.getId() == null) {
            throw new IllegalArgumentException("Only a stored user can be logged in");
        }
        return new CurrentUser(user.getId(), user.getEmail(), user.getRole());
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isSelf(long userId) {
        return id == userId;
    }
}
