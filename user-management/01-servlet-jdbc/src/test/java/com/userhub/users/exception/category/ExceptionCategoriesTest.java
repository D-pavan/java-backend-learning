package com.userhub.users.exception.category;

import com.userhub.users.exception.auth.AccessDeniedException;
import com.userhub.users.exception.auth.InvalidCredentialsException;
import com.userhub.users.exception.auth.NotAuthenticatedException;
import com.userhub.users.exception.auth.RegistrationDisabledException;
import com.userhub.users.exception.base.AppException;
import com.userhub.users.exception.user.DuplicateEmailException;
import com.userhub.users.exception.user.InvalidCurrentPasswordException;
import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.exception.user.LastAdminException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.exception.user.WeakPasswordException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ExceptionCategoriesTest {

    @Test
    void concreteExceptionsBelongToTheirCategory() {
        assertInstanceOf(NotFoundException.class, new UserNotFoundException(1));
        assertInstanceOf(ConflictException.class, new DuplicateEmailException("a@x.io"));
        assertInstanceOf(ConflictException.class, new LastAdminException());
        assertInstanceOf(ValidationException.class, new InvalidUserException(List.of("name is required")));
        assertInstanceOf(ValidationException.class, new WeakPasswordException(List.of("too short")));
        assertInstanceOf(ValidationException.class, new InvalidCurrentPasswordException());
        assertInstanceOf(UnauthorizedException.class, new InvalidCredentialsException());
        assertInstanceOf(UnauthorizedException.class, new NotAuthenticatedException());
        assertInstanceOf(ForbiddenException.class, new AccessDeniedException("not your account"));
        assertInstanceOf(ForbiddenException.class, new RegistrationDisabledException());
    }

    @Test
    void validationExceptionsCarryEveryError() {
        ValidationException e = new InvalidUserException(List.of("name is required", "email is required"));

        assertEquals(List.of("name is required", "email is required"), e.getErrors());
        assertEquals("name is required; email is required", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> new InvalidUserException(List.of()));
    }

    @Test
    void appExceptionsAreCheckedAndCarryACode() {
        AppException e = new DuplicateEmailException("a@x.io");

        assertFalse(RuntimeException.class.isAssignableFrom(AppException.class));
        assertEquals("EMAIL_TAKEN", e.getCode());
        assertEquals("Email already in use: a@x.io", e.getMessage());
    }
}
