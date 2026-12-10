package com.userhub.users.exception.user;

import com.userhub.users.exception.category.ValidationException;

import java.util.List;

public class InvalidUserException extends ValidationException {

    public InvalidUserException(List<String> errors) {
        super("INVALID_USER", errors);
    }
}
