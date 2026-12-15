package com.userhub.users.dto.auth.request;

import jakarta.validation.constraints.NotNull;

import com.userhub.users.validation.user.ValidEmail;
import com.userhub.users.validation.user.ValidName;

public record RegisterRequest(
        @NotNull(message = "name is required") @ValidName String name,
        @NotNull(message = "email is required") @ValidEmail String email,
        String password) {

    @Override
    public String toString() {
        return "RegisterRequest{name=" + name + ", email=" + email + ", password=***}";
    }
}
