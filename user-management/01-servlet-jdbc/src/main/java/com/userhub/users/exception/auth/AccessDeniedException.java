package com.userhub.users.exception.auth;

import com.userhub.users.exception.category.ForbiddenException;

public class AccessDeniedException extends ForbiddenException {

    public AccessDeniedException(String message) {
        super("ACCESS_DENIED", message);
    }
}
