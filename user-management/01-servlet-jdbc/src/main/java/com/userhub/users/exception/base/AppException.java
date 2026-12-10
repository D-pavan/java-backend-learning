package com.userhub.users.exception.base;

public abstract class AppException extends Exception {

    private final String code;

    protected AppException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
