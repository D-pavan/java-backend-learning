package com.userhub.users.exception.category;

import java.util.List;

import org.springframework.http.HttpStatus;

import com.userhub.users.exception.base.AppException;

public abstract class ValidationException extends AppException {

    private final List<String> errors;

    protected ValidationException(String code, List<String> errors) {
        super(HttpStatus.BAD_REQUEST, code, String.join("; ", errors));
        if (errors.isEmpty()) {
            throw new IllegalArgumentException("a ValidationException needs at least one error");
        }
        this.errors = List.copyOf(errors);
    }

    public List<String> getErrors() {
        return errors;
    }
}
