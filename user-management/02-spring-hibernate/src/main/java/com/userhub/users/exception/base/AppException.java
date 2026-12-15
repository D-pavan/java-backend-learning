package com.userhub.users.exception.base;

import org.springframework.http.HttpStatus;

/** Expected errors with an HTTP status and code. Unchecked, so @Transactional rolls back. */
public abstract class AppException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected AppException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
