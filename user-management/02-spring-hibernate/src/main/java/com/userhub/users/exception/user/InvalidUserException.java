package com.userhub.users.exception.user;

import java.util.List;

import com.userhub.users.exception.category.ValidationException;

public class InvalidUserException extends ValidationException {

    public InvalidUserException(List<String> errors) {
        super("INVALID_USER", errors);
    }
}
