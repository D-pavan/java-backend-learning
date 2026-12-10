package com.userhub.users.dto.user.request;

public record UpdateUserRequest(String name, String email, Boolean active) {
}
