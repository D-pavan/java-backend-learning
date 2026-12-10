package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

public abstract class NotFoundException extends AppException {

    protected NotFoundException(String code, String message) {
        super(code, message);
    }
}
