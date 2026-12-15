package com.userhub.users.validation.base;

import java.lang.annotation.Annotation;
import java.util.List;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/** Runs a Rule list; null is valid, so required fields also need @NotNull. */
public abstract class RuleValidator<A extends Annotation> implements ConstraintValidator<A, String> {

    private final List<Rule<String>> rules;

    protected RuleValidator(List<Rule<String>> rules) {
        this.rules = rules;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return Rule.firstBroken(rules, value.strip())
                .map(message -> {
                    context.disableDefaultConstraintViolation();
                    context.buildConstraintViolationWithTemplate(message).addConstraintViolation();
                    return false;
                })
                .orElse(true);
    }
}
