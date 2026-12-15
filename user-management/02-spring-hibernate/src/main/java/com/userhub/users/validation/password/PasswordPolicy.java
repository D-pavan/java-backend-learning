package com.userhub.users.validation.password;

import java.util.List;

import org.springframework.stereotype.Component;

import com.userhub.users.config.properties.AuthProperties;
import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.validation.base.Rule;

/** Reports every broken rule, not just the first. */
@Component
public class PasswordPolicy {

    public static final int MAX_LENGTH = 128;

    private final List<Rule<String>> rules;

    public PasswordPolicy(AuthProperties auth) {
        int minLength = auth.passwordMinLength();
        this.rules = List.of(
                new Rule<>(p -> p.length() < minLength, "password must be at least " + minLength + " characters"),
                new Rule<>(p -> p.length() > MAX_LENGTH, "password must be at most " + MAX_LENGTH + " characters"),
                new Rule<>(p -> p.chars().noneMatch(Character::isLetter), "password must contain a letter"),
                new Rule<>(p -> p.chars().noneMatch(Character::isDigit), "password must contain a digit"),
                new Rule<>(p -> !p.equals(p.strip()), "password must not start or end with whitespace"));
    }

    public void check(String password) {
        if (password == null || password.isEmpty()) {
            throw new WeakPasswordException(List.of("password is required"));
        }
        List<String> errors = Rule.allBroken(rules, password);
        if (!errors.isEmpty()) {
            throw new WeakPasswordException(errors);
        }
    }
}
