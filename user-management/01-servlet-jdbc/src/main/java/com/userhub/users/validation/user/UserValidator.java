package com.userhub.users.validation.user;

import com.userhub.users.exception.user.InvalidUserException;
import com.userhub.users.validation.base.Rule;
import com.userhub.users.validation.base.Validator;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.userhub.users.constants.AppConstants.UserLimits.EMAIL_MAX_LENGTH;
import static com.userhub.users.constants.AppConstants.UserLimits.NAME_MAX_LENGTH;

public class UserValidator implements Validator<UserFields> {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private static final List<Rule<String>> NAME_RULES = List.of(
            new Rule<>(String::isEmpty, "name is required"),
            new Rule<>(name -> name.length() > NAME_MAX_LENGTH, "name must be at most " + NAME_MAX_LENGTH + " characters"),
            new Rule<>(name -> name.chars().anyMatch(Character::isISOControl), "name must not contain control characters"));

    private static final List<Rule<String>> EMAIL_RULES = List.of(
            new Rule<>(String::isEmpty, "email is required"),
            new Rule<>(email -> email.length() > EMAIL_MAX_LENGTH, "email must be at most " + EMAIL_MAX_LENGTH + " characters"),
            new Rule<>(email -> !EMAIL.matcher(email).matches(), "email must look like name@example.com"));

    @Override
    public void validate(UserFields user) throws InvalidUserException {
        List<String> errors = Stream.of(
                        Rule.firstBroken(NAME_RULES, stripped(user.name())),
                        Rule.firstBroken(EMAIL_RULES, stripped(user.email())))
                .flatMap(Optional::stream)
                .toList();
        if (!errors.isEmpty()) {
            throw new InvalidUserException(errors);
        }
    }

    private static String stripped(String value) {
        return value == null ? "" : value.strip();
    }
}
