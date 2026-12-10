package com.userhub.users.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;

public final class AppConfig {

    public static final String PROFILE_KEY = "app.profile";

    static final String ENV_FILE_VAR = "ENV_FILE";
    static final String ENV_FILE_PROPERTY = "env.file";
    private static final Path DEFAULT_ENV_FILE = Path.of(".env");

    private static final String BASE_PROPERTIES = "properties/app/application.properties";
    private static final String PROFILE_PROPERTIES = "properties/profiles/application-%s.properties";

    private final Profile profile;
    private final Map<String, String> env;
    private final Map<String, String> dotEnv;
    private final Map<String, String> fileProperties;
    private final Path envDir;

    private AppConfig(Map<String, String> env, Map<String, String> dotEnv, Path envFile) {
        this.env = Map.copyOf(env);
        this.dotEnv = Map.copyOf(dotEnv);
        this.envDir = envFile.toAbsolutePath().getParent();
        this.profile = Profile.from(firstNonBlank(this.env.get(toEnvKey(PROFILE_KEY)),
                this.dotEnv.get(toEnvKey(PROFILE_KEY))));
        this.fileProperties = loadProperties(profile);
    }

    private static final class Holder {
        private static final Path ENV_FILE = resolveEnvFile(System.getenv(), System.getProperty(ENV_FILE_PROPERTY));
        private static final AppConfig INSTANCE = new AppConfig(System.getenv(), EnvLoader.load(ENV_FILE), ENV_FILE);
    }

    public static AppConfig get() {
        return Holder.INSTANCE;
    }

    public static Path envFile() {
        return Holder.ENV_FILE;
    }

    static Path resolveEnvFile(Map<String, String> env, String systemProperty) {
        String path = firstNonBlank(env.get(ENV_FILE_VAR), systemProperty);
        return path != null ? Path.of(path) : DEFAULT_ENV_FILE;
    }

    static AppConfig create(Map<String, String> env, Map<String, String> dotEnv) {
        return create(env, dotEnv, DEFAULT_ENV_FILE);
    }

    static AppConfig create(Map<String, String> env, Map<String, String> dotEnv, Path envFile) {
        return new AppConfig(env, dotEnv, envFile);
    }

    public Profile getProfile() {
        return profile;
    }

    public Optional<String> find(String key) {
        String envKey = toEnvKey(key);
        return Optional.ofNullable(firstNonBlank(env.get(envKey), dotEnv.get(envKey), fileProperties.get(key)));
    }

    public Path getPath(String key) {
        Path path = Path.of(require(key));
        String envKey = toEnvKey(key);
        // Relative paths in .env are resolved against the .env folder, not Tomcat's working directory.
        boolean fromDotEnv = !isSet(env.get(envKey)) && isSet(dotEnv.get(envKey));
        return path.isAbsolute() || !fromDotEnv ? path : envDir.resolve(path).normalize();
    }

    public String require(String key) {
        return find(key).orElseThrow(() -> new IllegalStateException(
                "Missing config '" + key + "' (set env var " + toEnvKey(key) + " or add it to a properties file)"));
    }

    public String getString(String key, String defaultValue) {
        return find(key).orElse(defaultValue);
    }

    public int getInt(String key) {
        return parseInt(key, require(key));
    }

    public int getInt(String key, int defaultValue) {
        return find(key).map(v -> parseInt(key, v)).orElse(defaultValue);
    }

    public boolean getBoolean(String key) {
        return parseBoolean(key, require(key));
    }

    public boolean getBoolean(String key, boolean defaultValue) {
        return find(key).map(v -> parseBoolean(key, v)).orElse(defaultValue);
    }

    public String sourceOf(String key) {
        String envKey = toEnvKey(key);
        if (isSet(env.get(envKey))) return "env var " + envKey;
        if (isSet(dotEnv.get(envKey))) return ".env " + envKey;
        if (isSet(fileProperties.get(key))) return "properties " + key;
        return "not set";
    }

    static String toEnvKey(String key) {
        return key.toUpperCase(Locale.ROOT).replace('.', '_').replace('-', '_');
    }

    private static Map<String, String> loadProperties(Profile profile) {
        Map<String, String> merged = new HashMap<>(readClasspathProperties(BASE_PROPERTIES, true));
        merged.putAll(readClasspathProperties(PROFILE_PROPERTIES.formatted(profile.id()), false));
        return Map.copyOf(merged);
    }

    private static Map<String, String> readClasspathProperties(String name, boolean required) {
        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                if (required) {
                    throw new IllegalStateException("Missing classpath resource " + name);
                }
                return Map.of();
            }
            Properties props = new Properties();
            props.load(in);
            return props.stringPropertyNames().stream()
                    .filter(key -> !props.getProperty(key).isBlank())
                    .collect(Collectors.toUnmodifiableMap(key -> key, key -> props.getProperty(key).strip()));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + name, e);
        }
    }

    private static int parseInt(String key, String value) {
        try {
            return Integer.parseInt(value.strip());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Config '" + key + "' must be a number but was '" + value + "'", e);
        }
    }

    private static boolean parseBoolean(String key, String value) {
        return switch (value.strip().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "1" -> true;
            case "false", "no", "0" -> false;
            default -> throw new IllegalStateException(
                    "Config '" + key + "' must be true/false but was '" + value + "'");
        };
    }

    private static boolean isSet(String value) {
        return value != null && !value.isBlank();
    }

    private static String firstNonBlank(String... values) {
        return Arrays.stream(values)
                .filter(AppConfig::isSet)
                .map(String::strip)
                .findFirst()
                .orElse(null);
    }
}
