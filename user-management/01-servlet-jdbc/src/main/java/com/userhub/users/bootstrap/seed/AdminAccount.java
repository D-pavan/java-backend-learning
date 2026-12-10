package com.userhub.users.bootstrap.seed;

public record AdminAccount(String name, String email, String password) {

    public boolean isConfigured() {
        return email != null && !email.isBlank() && password != null && !password.isEmpty();
    }

    @Override
    public String toString() {
        return "AdminAccount{name=" + name + ", email=" + email + ", password=***}";
    }
}
