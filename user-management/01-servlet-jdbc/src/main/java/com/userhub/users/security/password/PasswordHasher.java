package com.userhub.users.security.password;

public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String storedHash);

    boolean needsRehash(String storedHash);
}
