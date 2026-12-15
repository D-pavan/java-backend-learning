package com.userhub.users.validation.base;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

public record Rule<T>(Predicate<T> isBroken, String message) {

    public static <T> List<String> allBroken(List<Rule<T>> rules, T value) {
        return rules.stream()
                .filter(rule -> rule.isBroken().test(value))
                .map(Rule::message)
                .toList();
    }

    public static <T> Optional<String> firstBroken(List<Rule<T>> rules, T value) {
        return rules.stream()
                .filter(rule -> rule.isBroken().test(value))
                .map(Rule::message)
                .findFirst();
    }
}
