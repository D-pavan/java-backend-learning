package com.userhub.users.security.csrf;

import com.userhub.users.constants.AppConstants.Csrf;

import java.security.SecureRandom;
import java.util.Base64;

public final class CsrfTokenGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfTokenGenerator() {
    }

    public static String generate() {
        byte[] bytes = new byte[Csrf.TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
