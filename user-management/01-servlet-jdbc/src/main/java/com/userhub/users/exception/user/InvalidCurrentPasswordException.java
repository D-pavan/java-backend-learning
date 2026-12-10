package com.userhub.users.exception.user;

import com.userhub.users.exception.category.ValidationException;

import java.util.List;

public class InvalidCurrentPasswordException extends ValidationException {

    public InvalidCurrentPasswordException() {
        super("WRONG_CURRENT_PASSWORD", List.of("Current password is incorrect"));
    }
}
