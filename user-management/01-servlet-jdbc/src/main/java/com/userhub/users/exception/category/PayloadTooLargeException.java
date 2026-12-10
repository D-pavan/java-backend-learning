package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

public abstract class PayloadTooLargeException extends AppException {

    protected PayloadTooLargeException(String code, String message) {
        super(code, message);
    }
}
