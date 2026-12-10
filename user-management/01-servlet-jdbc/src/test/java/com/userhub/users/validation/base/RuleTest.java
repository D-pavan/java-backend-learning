package com.userhub.users.validation.base;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RuleTest {

    private static final List<Rule<Integer>> RULES = List.of(
            new Rule<>(n -> n < 0, "negative"),
            new Rule<>(n -> n % 2 != 0, "odd"),
            new Rule<>(n -> n > 100, "too big"));

    @Test
    void allBrokenListsEveryBrokenRuleInOrder() {
        assertEquals(List.of("negative", "odd"), Rule.allBroken(RULES, -3));
        assertEquals(List.of(), Rule.allBroken(RULES, 4));
    }

    @Test
    void firstBrokenStopsAtTheFirstOne() {
        assertEquals(Optional.of("negative"), Rule.firstBroken(RULES, -3));
        assertEquals(Optional.empty(), Rule.firstBroken(RULES, 4));
    }

    @Test
    void firstBrokenIsLazy() {
        AtomicInteger evaluated = new AtomicInteger();
        List<Rule<String>> rules = List.of(
                new Rule<>(s -> { evaluated.incrementAndGet(); return s.isEmpty(); }, "required"),
                new Rule<>(s -> { evaluated.incrementAndGet(); return s.length() > 3; }, "too long"));

        Rule.firstBroken(rules, "");

        assertEquals(1, evaluated.get());
    }
}
