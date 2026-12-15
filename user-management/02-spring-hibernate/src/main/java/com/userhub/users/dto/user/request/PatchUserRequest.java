package com.userhub.users.dto.user.request;

import jakarta.validation.constraints.AssertTrue;

import com.userhub.users.validation.user.ValidEmail;
import com.userhub.users.validation.user.ValidName;

public record PatchUserRequest(
        @ValidName String name,
        @ValidEmail String email,
        Boolean active) {

    @AssertTrue(message = "send at least one of name, email, active")
    public boolean isAnyFieldSent() {
        return name != null || email != null || active != null;
    }
}
