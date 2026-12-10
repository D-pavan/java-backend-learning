package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

public abstract class ForbiddenException extends AppException {

    protected ForbiddenException(String code, String message) {
        super(code, message);
    }
}
