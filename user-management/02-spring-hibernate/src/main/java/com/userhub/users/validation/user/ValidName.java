package com.userhub.users.validation.user;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.ElementType.RECORD_COMPONENT;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.util.List;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import com.userhub.users.model.user.User;
import com.userhub.users.validation.base.Rule;
import com.userhub.users.validation.base.RuleValidator;

@Target({FIELD, PARAMETER, RECORD_COMPONENT})
@Retention(RUNTIME)
@Constraint(validatedBy = ValidName.Validator.class)
public @interface ValidName {

    String message() default "name is invalid";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator extends RuleValidator<ValidName> {
        private static final List<Rule<String>> RULES = List.of(
                new Rule<>(String::isEmpty, "name is required"),
                new Rule<>(name -> name.length() > User.NAME_MAX_LENGTH,
                        "name must be at most " + User.NAME_MAX_LENGTH + " characters"),
                new Rule<>(name -> name.chars().anyMatch(Character::isISOControl),
                        "name must not contain control characters"));

        public Validator() {
            super(RULES);
        }
    }
}
