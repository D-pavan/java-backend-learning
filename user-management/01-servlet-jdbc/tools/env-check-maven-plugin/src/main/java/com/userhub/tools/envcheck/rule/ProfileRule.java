package com.userhub.tools.envcheck.rule;

import com.userhub.tools.envcheck.env.KeyLookup;

import java.util.ArrayList;
import java.util.List;

public class ProfileRule {

    private String profile;

    private List<String> keys = new ArrayList<>();

    private String whenKey;
    private String whenValue;
    private String whenDefault;

    public ProfileRule() {
    }

    public ProfileRule(String profile, List<String> keys) {
        this(profile, keys, null, null, null);
    }

    public ProfileRule(String profile, List<String> keys, String whenKey, String whenValue, String whenDefault) {
        this.profile = profile;
        this.keys = new ArrayList<>(keys);
        this.whenKey = whenKey;
        this.whenValue = whenValue;
        this.whenDefault = whenDefault;
    }

    public String getProfile() {
        return profile;
    }

    public List<String> getKeys() {
        return keys == null ? List.of() : List.copyOf(keys);
    }

    public boolean appliesTo(String activeProfile, KeyLookup lookup) {
        return profile != null && profile.strip().equalsIgnoreCase(activeProfile) && conditionHolds(lookup);
    }

    private boolean conditionHolds(KeyLookup lookup) {
        if (whenKey == null || whenKey.isBlank()) {
            return true;
        }
        String actual = lookup.find(whenKey.strip()).orElse(whenDefault);
        return actual != null && whenValue != null && actual.strip().equalsIgnoreCase(whenValue.strip());
    }
}
