package com.userhub.users.exception.user;

import com.userhub.users.exception.category.ValidationException;

import java.util.List;

public class WeakPasswordException extends ValidationException {

    public WeakPasswordException(List<String> errors) {
        super("WEAK_PASSWORD", errors);
    }
}
