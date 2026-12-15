package com.userhub.users.exception.category;

import org.springframework.http.HttpStatus;

import com.userhub.users.exception.base.AppException;

public abstract class UnauthorizedException extends AppException {

    protected UnauthorizedException(String code, String message) {
        super(HttpStatus.UNAUTHORIZED, code, message);
    }
}
