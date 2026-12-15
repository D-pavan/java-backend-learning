package com.userhub.users.web.error;

import java.time.Instant;
import java.util.List;

import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.category.ValidationException;

/** Error response body. */
public record ApiError(int status, String code, String message, List<String> errors, String path, Instant timestamp) {

    public static ApiError of(AppException e, String path) {
        List<String> errors = e instanceof ValidationException v ? v.getErrors() : List.of();
        return new ApiError(e.getStatus().value(), e.getCode(), e.getMessage(), errors, path, Instant.now());
    }
}
