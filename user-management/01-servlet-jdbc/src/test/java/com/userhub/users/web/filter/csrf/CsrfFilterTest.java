package com.userhub.users.web.filter.csrf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsrfFilterTest {

    @ParameterizedTest
    @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
    void stateChangingMethodsNeedAToken(String method) {
        assertTrue(CsrfFilter.needsToken(method, "/api/users/5"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"GET", "HEAD", "OPTIONS"})
    void safeMethodsDoNot(String method) {
        assertFalse(CsrfFilter.needsToken(method, "/api/users"));
    }

    @Test
    void loginAndRegisterAreExemptButLogoutIsNot() {
        assertFalse(CsrfFilter.needsToken("POST", "/api/auth/login"));
        assertFalse(CsrfFilter.needsToken("POST", "/api/auth/register"));
        assertTrue(CsrfFilter.needsToken("POST", "/api/auth/logout"));
    }

    @Test
    void tokensMustBePresentAndEqual() {
        assertTrue(CsrfFilter.tokensMatch("abc", "abc"));
        assertFalse(CsrfFilter.tokensMatch("abc", "abd"));
        assertFalse(CsrfFilter.tokensMatch("abc", null));
        assertFalse(CsrfFilter.tokensMatch(null, "abc"));
        assertFalse(CsrfFilter.tokensMatch(null, null));
    }
}
