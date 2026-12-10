package com.userhub.users.dto.user.request;

public record PatchUserRequest(String name, String email, Boolean active) {

    public boolean isEmpty() {
        return name == null && email == null && active == null;
    }
}
