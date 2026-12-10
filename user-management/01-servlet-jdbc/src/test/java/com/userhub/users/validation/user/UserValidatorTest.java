package com.userhub.users.validation.user;

import com.userhub.users.exception.user.InvalidUserException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UserValidatorTest {

    private final UserValidator validator = new UserValidator();

    private List<String> errorsFor(String name, String email) {
        return assertThrows(InvalidUserException.class, () -> validator.validate(new UserFields(name, email))).getErrors();
    }

    @Test
    void acceptsAValidUser() {
        assertDoesNotThrow(() -> validator.validate(new UserFields("  Ann Lee ", " Ann.Lee+work@example.co.in ")));
    }

    @Test
    void reportsEveryProblemAtOnce() {
        assertEquals(List.of("name is required", "email is required"), errorsFor(null, "  "));
    }

    @Test
    void nameRules() {
        assertEquals(List.of("name must be at most 100 characters"), errorsFor("x".repeat(101), "a@b.io"));
        assertEquals(List.of("name must not contain control characters"), errorsFor("Ann\nINFO fake log line", "a@b.io"));
        assertDoesNotThrow(() -> validator.validate(new UserFields("x".repeat(100), "a@b.io")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"plain", "a@b", "@b.io", "a@.io x", "a b@c.io", "a@@b.io"})
    void rejectsMalformedEmails(String email) {
        assertEquals(List.of("email must look like name@example.com"), errorsFor("Ann", email));
    }

    @Test
    void rejectsTooLongEmail() {
        assertEquals(List.of("email must be at most 254 characters"), errorsFor("Ann", "a".repeat(250) + "@b.io"));
    }
}
