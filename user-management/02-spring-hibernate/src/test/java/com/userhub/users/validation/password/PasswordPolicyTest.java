package com.userhub.users.validation.password;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.userhub.users.config.properties.AuthProperties;
import com.userhub.users.exception.user.WeakPasswordException;

class PasswordPolicyTest {

    private final PasswordPolicy policy = new PasswordPolicy(new AuthProperties(true, 8));

    @Test
    void acceptsAGoodPassword() {
        assertThatCode(() -> policy.check("secret123")).doesNotThrowAnyException();
    }

    @Test
    void listsEveryBrokenRule() {
        assertThatThrownBy(() -> policy.check(" abc "))
                .isInstanceOf(WeakPasswordException.class)
                .extracting("errors").asList()
                .containsExactly(
                        "password must be at least 8 characters",
                        "password must contain a digit",
                        "password must not start or end with whitespace");
    }

    @Test
    void missingPasswordIsRequired() {
        assertThatThrownBy(() -> policy.check(null))
                .extracting("errors").asList().containsExactly("password is required");
        assertThatThrownBy(() -> policy.check(""))
                .extracting("errors").asList().containsExactly("password is required");
    }

    @Test
    void minimumLengthComesFromConfig() {
        PasswordPolicy prod = new PasswordPolicy(new AuthProperties(false, 12));
        assertThatThrownBy(() -> prod.check("secret12345"))
                .extracting("errors").asList().containsExactly("password must be at least 12 characters");
    }

    @Test
    void codeIsWeakPassword() {
        assertThatThrownBy(() -> policy.check("12345678"))
                .isInstanceOf(WeakPasswordException.class)
                .hasFieldOrPropertyWithValue("code", "WEAK_PASSWORD")
                .hasMessage("password must contain a letter");
    }
}
