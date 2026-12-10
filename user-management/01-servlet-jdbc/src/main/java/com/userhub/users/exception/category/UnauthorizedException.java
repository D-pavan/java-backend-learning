package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

public abstract class UnauthorizedException extends AppException {

    protected UnauthorizedException(String code, String message) {
        super(code, message);
    }
}
