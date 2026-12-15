package com.userhub.users.validation.user;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.List;
import java.util.regex.Pattern;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import com.userhub.users.model.user.User;
import com.userhub.users.validation.base.Rule;
import com.userhub.users.validation.base.RuleValidator;

@Target({FIELD, PARAMETER, RECORD_COMPONENT})
@Retention(RUNTIME)
@Constraint(validatedBy = ValidEmail.Validator.class)
public @interface ValidEmail {

    String message() default "email is invalid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator extends RuleValidator<ValidEmail> {
        private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

        private static final List<Rule<String>> RULES = List.of(
                new Rule<>(String::isEmpty, "email is required"),
                new Rule<>(email -> email.length() > User.EMAIL_MAX_LENGTH,
                        "email must be at most " + User.EMAIL_MAX_LENGTH + " characters"),
                new Rule<>(email -> !EMAIL.matcher(email).matches(), "email must look like name@example.com"));

        public Validator() {
            super(RULES);
        }
    }
}
