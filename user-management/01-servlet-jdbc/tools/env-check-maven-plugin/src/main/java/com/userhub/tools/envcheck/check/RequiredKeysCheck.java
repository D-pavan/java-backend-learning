package com.userhub.tools.envcheck.check;

import com.userhub.tools.envcheck.env.KeyLookup;
import com.userhub.tools.envcheck.rule.ProfileRule;

import java.util.List;

public final class RequiredKeysCheck {

    private RequiredKeysCheck() {
    }

    public static List<String> requiredKeys(List<ProfileRule> rules, String profile, KeyLookup lookup) {
        return rules.stream()
                .filter(rule -> rule.appliesTo(profile, lookup))
                .flatMap(rule -> rule.getKeys().stream())
                .map(String::strip)
                .filter(key -> !key.isEmpty())
                .distinct()
                .toList();
    }

    public static List<String> missingKeys(List<String> required, KeyLookup lookup) {
        return required.stream().filter(key -> !lookup.isSet(key)).toList();
    }
}
