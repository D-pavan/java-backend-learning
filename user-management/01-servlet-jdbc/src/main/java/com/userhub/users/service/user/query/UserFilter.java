package com.userhub.users.service.user.query;

import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;

import java.util.function.Predicate;

public record UserFilter(Role role, Boolean active) {

    public static UserFilter none() {
        return new UserFilter(null, null);
    }

    public Predicate<User> asPredicate() {
        Predicate<User> byRole = user -> role == null || user.getRole() == role;
        Predicate<User> byActive = user -> active == null || user.isActive() == active;
        return byRole.and(byActive);
    }
}
