package com.userhub.users.constants;

import java.util.Set;

public final class AppConstants {

    private AppConstants() {
    }

    public static final class PasswordHash {

        public static final int ITERATIONS = 600_000;
        public static final String ALGORITHM_ID = "pbkdf2_sha256";
        public static final String JCA_ALGORITHM = "PBKDF2WithHmacSHA256";
        public static final int SALT_BYTES = 16;
        public static final int HASH_BITS = 256;
        public static final String SEPARATOR = "$";

        private PasswordHash() {
        }
    }

    public static final class PasswordLimits {

        public static final int MAX_LENGTH = 128;

        private PasswordLimits() {
        }
    }

    public static final class Api {

        public static final String HEALTH_PATH = "/health";
        public static final String AUTH_PATH = "/api/auth";
        public static final String USERS_PATH = "/api/users";
        public static final String LOGIN_PATH = AUTH_PATH + "/login";
        public static final String REGISTER_PATH = AUTH_PATH + "/register";
        public static final String PROTECTED_PREFIX = "/api/";
        public static final Set<String> PUBLIC_PATHS = Set.of(HEALTH_PATH, LOGIN_PATH, REGISTER_PATH);

        private Api() {
        }
    }

    public static final class Csrf {

        public static final String HEADER_NAME = "X-CSRF-Token";
        public static final int TOKEN_BYTES = 32;

        private Csrf() {
        }
    }

    public static final class Avatar {

        public static final int MAX_BYTES = 2 * 1024 * 1024;
        public static final int CACHE_MAX_AGE_SECONDS = 24 * 60 * 60;

        private Avatar() {
        }
    }

    public static final class Logging {

        public static final String REQUEST_ID_HEADER = "X-Request-Id";
        public static final String MDC_REQUEST_ID = "requestId";
        public static final String MDC_USER_ID = "userId";

        private Logging() {
        }
    }

    public static final class Session {

        public static final String CURRENT_USER_ATTRIBUTE = "currentUser";
        public static final String CSRF_TOKEN_ATTRIBUTE = "csrfToken";

        private Session() {
        }
    }

    public static final class UserLimits {

        public static final int NAME_MAX_LENGTH = 100;
        public static final int EMAIL_MAX_LENGTH = 254;

        private UserLimits() {
        }
    }
}
