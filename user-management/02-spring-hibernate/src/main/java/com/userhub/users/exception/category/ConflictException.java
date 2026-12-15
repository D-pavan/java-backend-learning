package com.userhub.users.exception.category;

import org.springframework.http.HttpStatus;

import com.userhub.users.exception.base.AppException;

public abstract class ConflictException extends AppException {

    protected ConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }
}
