package com.userhub.tools.envcheck.env;

import java.util.Map;
import java.util.Optional;

public final class KeyLookup {

    private final Map<String, String> environment;
    private final Map<String, String> dotEnv;

    public KeyLookup(Map<String, String> environment, Map<String, String> dotEnv) {
        this.environment = Map.copyOf(environment);
        this.dotEnv = Map.copyOf(dotEnv);
    }

    public Optional<String> find(String key) {
        return Optional.ofNullable(environment.get(key)).filter(value -> !value.isBlank())
                .or(() -> Optional.ofNullable(dotEnv.get(key)).filter(value -> !value.isBlank()));
    }

    public boolean isSet(String key) {
        return find(key).isPresent();
    }
}
