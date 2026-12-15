package com.userhub.users.dto.user.request;

import jakarta.validation.constraints.NotNull;

import com.userhub.users.model.user.Role;
import com.userhub.users.validation.user.ValidEmail;
import com.userhub.users.validation.user.ValidName;

public record CreateUserRequest(
        @NotNull(message = "name is required") @ValidName String name,
        @NotNull(message = "email is required") @ValidEmail String email,
        String password,
        Role role) {

    @Override
    public String toString() {
        return "CreateUserRequest{name=" + name + ", email=" + email + ", role=" + role + ", password=***}";
    }
}
