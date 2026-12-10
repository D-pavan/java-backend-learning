package com.userhub.users.exception.category;

import com.userhub.users.exception.base.AppException;

import java.util.List;

public abstract class ValidationException extends AppException {

    private final List<String> errors;

    protected ValidationException(String code, List<String> errors) {
        super(code, String.join("; ", errors));
        if (errors.isEmpty()) {
            throw new IllegalArgumentException("a ValidationException needs at least one error");
        }
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
