package com.userhub.users.web.error;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.request.MalformedRequestException;
import com.userhub.users.exception.request.RequestTooLargeException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.UserNotFoundException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExceptionMapperTest {

    @Test
    void categoryDecidesTheStatus() {
        assertEquals(400, ExceptionMapper.statusOf(new InvalidUserException(List.of("name is required"))));
        assertEquals(400, ExceptionMapper.statusOf(new MalformedRequestException("bad json")));
        assertEquals(401, ExceptionMapper.statusOf(new InvalidCredentialsException()));
        assertEquals(403, ExceptionMapper.statusOf(new AccessDeniedException("no")));
        assertEquals(404, ExceptionMapper.statusOf(new UserNotFoundException(5)));
        assertEquals(409, ExceptionMapper.statusOf(new DuplicateEmailException("a@x.io")));
        assertEquals(413, ExceptionMapper.statusOf(new RequestTooLargeException(1024)));
    }

    @Test
    void validationErrorsAreListed() {
        ApiError error = ExceptionMapper.toApiError(
                new InvalidUserException(List.of("name is required", "email is required")), "/api/users");

        assertEquals(400, error.status());
        assertEquals("INVALID_USER", error.code());
        assertEquals(List.of("name is required", "email is required"), error.errors());
        assertEquals("/api/users", error.path());
    }

    @Test
    void otherErrorsHaveAnEmptyList() {
        assertTrue(ExceptionMapper.toApiError(new UserNotFoundException(5), "/api/users/5").errors().isEmpty());
    }

    @Test
    void internalErrorRevealsNothing() {
        ApiError error = ExceptionMapper.internalError("/api/users");

        assertEquals(500, error.status());
        assertEquals("INTERNAL_ERROR", error.code());
    }
}
