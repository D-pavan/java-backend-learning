package com.userhub.users.dto.user.request;

import jakarta.validation.constraints.NotNull;

import com.userhub.users.validation.user.ValidEmail;
import com.userhub.users.validation.user.ValidName;

public record UpdateUserRequest(
        @NotNull(message = "name is required") @ValidName String name,
        @NotNull(message = "email is required") @ValidEmail String email,
        @NotNull(message = "active is required") Boolean active) {
}
