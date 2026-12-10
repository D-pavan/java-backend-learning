package com.userhub.users.config;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public final class EnvLoader {

    private EnvLoader() {
    }

    public static Map<String, String> load(Path file) {
        if (!Files.isRegularFile(file)) {
            return Map.of();
        }
        try {
            return parse(Files.readAllLines(file, StandardCharsets.UTF_8), file.toString());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    static Map<String, String> parse(List<String> lines, String sourceName) {
        return IntStream.range(0, lines.size())
                .filter(i -> isEntry(lines.get(i)))
                .mapToObj(i -> parseLine(lines.get(i), sourceName, i + 1))
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (earlier, later) -> later));
    }

    private static boolean isEntry(String line) {
        String stripped = line.strip();
        return !stripped.isEmpty() && !stripped.startsWith("#");
    }

    private static Map.Entry<String, String> parseLine(String rawLine, String sourceName, int lineNumber) {
        String line = rawLine.strip();
        if (line.startsWith("export ")) {
            line = line.substring("export ".length()).strip();
        }
        int eq = line.indexOf('=');
        if (eq <= 0) {
            throw new IllegalStateException(sourceName + ":" + lineNumber + " is not KEY=value: '" + rawLine + "'");
        }
        return Map.entry(line.substring(0, eq).strip(), parseValue(line.substring(eq + 1).strip()));
    }

    private static String parseValue(String raw) {
        if (raw.length() >= 2) {
            char first = raw.charAt(0);
            char last = raw.charAt(raw.length() - 1);
            if ((first == '"' || first == '\'') && first == last) {
                return raw.substring(1, raw.length() - 1);
            }
        }
        int comment = raw.indexOf(" #");
        return (comment >= 0 ? raw.substring(0, comment) : raw).strip();
    }
}
