package com.userhub.users.web.error;

import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.category.ConflictException;
import com.userhub.users.exception.category.ForbiddenException;
import com.userhub.users.exception.category.NotFoundException;
import com.userhub.users.exception.category.PayloadTooLargeException;
import com.userhub.users.exception.category.UnauthorizedException;
import com.userhub.users.exception.category.ValidationException;
import jakarta.servlet.http.HttpServletResponse;

import java.time.Instant;
import java.util.List;

public final class ExceptionMapper {

    private ExceptionMapper() {
    }

    public static int statusOf(AppException e) {
        return switch (e) {
            case ValidationException ignored -> HttpServletResponse.SC_BAD_REQUEST;
            case UnauthorizedException ignored -> HttpServletResponse.SC_UNAUTHORIZED;
            case ForbiddenException ignored -> HttpServletResponse.SC_FORBIDDEN;
            case NotFoundException ignored -> HttpServletResponse.SC_NOT_FOUND;
            case ConflictException ignored -> HttpServletResponse.SC_CONFLICT;
            case PayloadTooLargeException ignored -> HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE;
            default -> HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
        };
    }

    public static ApiError toApiError(AppException e, String path) {
        List<String> errors = e instanceof ValidationException v ? v.getErrors() : List.of();
        return new ApiError(statusOf(e), e.getCode(), e.getMessage(), errors, path, Instant.now());
    }

    public static ApiError internalError(String path) {
        return new ApiError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong; it has been logged", List.of(), path, Instant.now());
    }

    public static ApiError methodNotAllowed(String method, String path) {
        return new ApiError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED",
                method + " is not supported here", List.of(), path, Instant.now());
    }
}
