package com.userhub.users.validation.password;

import com.userhub.users.exception.user.WeakPasswordException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasswordPolicyValidatorTest {

    private final PasswordPolicyValidator validator = new PasswordPolicyValidator(8);

    private List<String> errorsFor(String password) {
        return assertThrows(WeakPasswordException.class, () -> validator.validate(password)).getErrors();
    }

    @Test
    void acceptsAStrongEnoughPassword() {
        assertDoesNotThrow(() -> validator.validate("change-me-123"));
        assertDoesNotThrow(() -> validator.validate("abcdefg1"));
    }

    @Test
    void requiresAPassword() {
        assertEquals(List.of("password is required"), errorsFor(null));
        assertEquals(List.of("password is required"), errorsFor(""));
    }

    @Test
    void reportsEveryBrokenRule() {
        assertEquals(List.of("password must be at least 8 characters", "password must contain a digit"), errorsFor("abc"));
        assertEquals(List.of("password must contain a letter"), errorsFor("12345678"));
        assertEquals(List.of("password must not start or end with whitespace"), errorsFor(" abcdefg1"));
        assertEquals(List.of("password must be at most 128 characters"), errorsFor("a1".repeat(65)));
    }

    @Test
    void minLengthComesFromConfig() {
        PasswordPolicyValidator prod = new PasswordPolicyValidator(12);

        assertEquals(List.of("password must be at least 12 characters"),
                assertThrows(WeakPasswordException.class, () -> prod.validate("abcdefg1")).getErrors());
        assertThrows(IllegalArgumentException.class, () -> new PasswordPolicyValidator(0));
    }

    @Test
    void neverPutsThePasswordInTheMessage() {
        WeakPasswordException e = assertThrows(WeakPasswordException.class, () -> validator.validate("secret"));
        assertFalse(e.getMessage().contains("secret"));
    }
}
