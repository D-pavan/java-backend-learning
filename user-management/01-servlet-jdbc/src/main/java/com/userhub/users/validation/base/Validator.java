package com.userhub.users.validation.base;

import com.userhub.users.exception.category.ValidationException;

@FunctionalInterface
public interface Validator<T> {

    void validate(T value) throws ValidationException;
}
