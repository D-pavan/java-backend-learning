package com.userhub.users.exception.user;

import java.util.List;

import com.userhub.users.exception.category.ValidationException;

public class WeakPasswordException extends ValidationException {

    public WeakPasswordException(List<String> errors) {
        super("WEAK_PASSWORD", errors);
    }
}
