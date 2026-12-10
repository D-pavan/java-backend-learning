package com.userhub.users.exception.auth;

import com.userhub.users.exception.category.UnauthorizedException;

public class NotAuthenticatedException extends UnauthorizedException {

    public NotAuthenticatedException() {
        super("NOT_AUTHENTICATED", "Login required");
    }
}
