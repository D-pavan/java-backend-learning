package com.userhub.users.exception.user;

import java.util.List;

import com.userhub.users.exception.category.ValidationException;

public class InvalidCurrentPasswordException extends ValidationException {

    public InvalidCurrentPasswordException() {
        super("WRONG_CURRENT_PASSWORD", List.of("Current password is incorrect"));
    }
}
