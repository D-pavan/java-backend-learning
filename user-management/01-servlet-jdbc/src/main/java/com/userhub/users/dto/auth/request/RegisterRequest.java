package com.userhub.users.dto.auth.request;

public record RegisterRequest(String name, String email, String password) {

    @Override
    public String toString() {
        return "RegisterRequest{name=" + name + ", email=" + email + ", password=***}";
    }
}
