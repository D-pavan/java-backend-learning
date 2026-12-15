package com.userhub.users.exception.category;

import org.springframework.http.HttpStatus;

import com.userhub.users.exception.base.AppException;

public abstract class NotFoundException extends AppException {

    protected NotFoundException(String code, String message) {
        super(HttpStatus.NOT_FOUND, code, message);
    }
}
