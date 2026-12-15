package com.userhub.users.exception.category;

import org.springframework.http.HttpStatus;

import com.userhub.users.exception.base.AppException;

public abstract class PayloadTooLargeException extends AppException {

    protected PayloadTooLargeException(String code, String message) {
        super(HttpStatus.CONTENT_TOO_LARGE, code, message);
    }
}
