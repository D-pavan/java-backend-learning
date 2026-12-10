package com.userhub.tools.envcheck.profile;

import com.userhub.tools.envcheck.env.KeyLookup;

import java.util.Locale;

public final class ActiveProfile {

    public static final String PROFILE_KEY = "APP_PROFILE";
    public static final String DEFAULT_PROFILE = "dev";

    private ActiveProfile() {
    }

    public static String resolve(String configured, KeyLookup lookup) {
        String profile = configured != null && !configured.isBlank()
                ? configured
                : lookup.find(PROFILE_KEY).orElse(DEFAULT_PROFILE);
        return profile.strip().toLowerCase(Locale.ROOT);
    }
}
