package com.userhub.users.exception.auth;

import com.userhub.users.exception.category.ForbiddenException;

public class CsrfTokenMismatchException extends ForbiddenException {

    public CsrfTokenMismatchException() {
        super("CSRF_TOKEN_INVALID", "Missing or wrong X-CSRF-Token header");
    }
}
