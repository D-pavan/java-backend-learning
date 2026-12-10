package com.userhub.users.web.filter.auth;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthFilterTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/users", "/api/users/5", "/api/users/5/role", "/api/auth/me", "/api/auth/logout"})
    void apiPathsNeedASession(String path) {
        assertTrue(AuthFilter.isProtected(path));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/health", "/api/auth/login", "/api/auth/register", "/", "/favicon.ico"})
    void publicAndNonApiPathsDoNot(String path) {
        assertFalse(AuthFilter.isProtected(path));
    }
}
