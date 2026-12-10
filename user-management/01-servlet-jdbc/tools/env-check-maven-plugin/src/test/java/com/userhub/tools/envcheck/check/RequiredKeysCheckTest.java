package com.userhub.tools.envcheck.check;

import com.userhub.tools.envcheck.env.KeyLookup;
import com.userhub.tools.envcheck.rule.ProfileRule;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RequiredKeysCheckTest {

    private static final List<ProfileRule> RULES = List.of(
            new ProfileRule("prod", List.of("ADMIN_EMAIL", "ADMIN_PASSWORD", "LOG_DIR")),
            new ProfileRule("PROD", List.of("LOG_DIR", " ")),
            new ProfileRule("dev", List.of()));

    private static final KeyLookup NOTHING_SET = new KeyLookup(Map.of(), Map.of());

    @Test
    void collectsKeysOfTheActiveProfileOnly() {
        assertEquals(List.of("ADMIN_EMAIL", "ADMIN_PASSWORD", "LOG_DIR"),
                RequiredKeysCheck.requiredKeys(RULES, "prod", NOTHING_SET));
        assertEquals(List.of(), RequiredKeysCheck.requiredKeys(RULES, "dev", NOTHING_SET));
        assertEquals(List.of(), RequiredKeysCheck.requiredKeys(RULES, "staging", NOTHING_SET));
    }

    @Test
    void conditionalRuleAppliesOnlyWhenTheKeyHasTheValueOrItsDefault() {
        List<ProfileRule> rules = List.of(
                new ProfileRule("dev", List.of("DB_URL", "DB_PASSWORD"), "REPOSITORY_TYPE", "jdbc", "jdbc"));
        List<String> dbKeys = List.of("DB_URL", "DB_PASSWORD");

        assertEquals(dbKeys, RequiredKeysCheck.requiredKeys(rules, "dev", NOTHING_SET));
        assertEquals(dbKeys, RequiredKeysCheck.requiredKeys(rules, "dev",
                new KeyLookup(Map.of(), Map.of("REPOSITORY_TYPE", " JDBC "))));
        assertEquals(List.of(), RequiredKeysCheck.requiredKeys(rules, "dev",
                new KeyLookup(Map.of(), Map.of("REPOSITORY_TYPE", "memory"))));
        assertEquals(List.of(), RequiredKeysCheck.requiredKeys(rules, "dev",
                new KeyLookup(Map.of("REPOSITORY_TYPE", "memory"), Map.of("REPOSITORY_TYPE", "jdbc"))));
    }

    @Test
    void blankCountsAsMissingAndEnvironmentCountsAsSet() {
        KeyLookup lookup = new KeyLookup(Map.of("ADMIN_PASSWORD", "s3cret-value"), Map.of("ADMIN_EMAIL", "  ", "LOG_DIR", "/var/log"));

        assertEquals(List.of("ADMIN_EMAIL"),
                RequiredKeysCheck.missingKeys(List.of("ADMIN_EMAIL", "ADMIN_PASSWORD", "LOG_DIR"), lookup));
    }
}
