package com.userhub.users.dto.user.request;

import com.userhub.users.model.user.Role;

public record CreateUserRequest(String name, String email, String password, Role role) {

    @Override
    public String toString() {
        return "CreateUserRequest{name=" + name + ", email=" + email + ", role=" + role + ", password=***}";
    }
}
