package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

public abstract class ConflictException extends AppException {

    protected ConflictException(String code, String message) {
        super(code, message);
    }
}
