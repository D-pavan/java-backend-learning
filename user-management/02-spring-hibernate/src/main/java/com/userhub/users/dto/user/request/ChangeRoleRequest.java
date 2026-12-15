package com.userhub.users.dto.user.request;

import jakarta.validation.constraints.NotNull;

import com.userhub.users.model.user.Role;

public record ChangeRoleRequest(@NotNull(message = "role is required") Role role) {
}
