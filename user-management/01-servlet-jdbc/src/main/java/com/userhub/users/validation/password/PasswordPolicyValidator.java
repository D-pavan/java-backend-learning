package com.userhub.users.validation.password;

import com.userhub.users.exception.user.WeakPasswordException;
import com.userhub.users.validation.base.Rule;
import com.userhub.users.validation.base.Validator;

import java.util.List;

import static com.userhub.users.constants.AppConstants.PasswordLimits.MAX_LENGTH;

public class PasswordPolicyValidator implements Validator<String> {

    private final int minLength;
    private final List<Rule<String>> rules;

    public PasswordPolicyValidator(int minLength) {
        if (minLength < 1 || minLength > MAX_LENGTH) {
            throw new IllegalArgumentException("password.min.length must be 1.." + MAX_LENGTH + ", was " + minLength);
        }
        this.minLength = minLength;
        this.rules = List.of(
                new Rule<>(p -> p.length() < minLength, "password must be at least " + minLength + " characters"),
                new Rule<>(p -> p.length() > MAX_LENGTH, "password must be at most " + MAX_LENGTH + " characters"),
                new Rule<>(p -> p.chars().noneMatch(Character::isLetter), "password must contain a letter"),
                new Rule<>(p -> p.chars().noneMatch(Character::isDigit), "password must contain a digit"),
                new Rule<>(p -> !p.equals(p.strip()), "password must not start or end with whitespace"));
    }

    @Override
    public void validate(String password) throws WeakPasswordException {
        if (password == null || password.isEmpty()) {
            throw new WeakPasswordException(List.of("password is required"));
        }
        List<String> errors = Rule.allBroken(rules, password);
        if (!errors.isEmpty()) {
            throw new WeakPasswordException(errors);
        }
    }

    public int getMinLength() {
        return minLength;
    }
}
