package com.userhub.tools.envcheck.env;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class DotEnvReader {

    private DotEnvReader() {
    }

    public static Map<String, String> read(Path file) throws IOException {
        return Files.isRegularFile(file) ? parse(Files.readAllLines(file, StandardCharsets.UTF_8)) : Map.of();
    }

    static Map<String, String> parse(List<String> lines) {
        return lines.stream()
                .map(String::strip)
                .filter(line -> !line.isEmpty() && !line.startsWith("#") && line.contains("="))
                .map(line -> line.startsWith("export ") ? line.substring("export ".length()).strip() : line)
                .collect(Collectors.toUnmodifiableMap(
                        line -> line.substring(0, line.indexOf('=')).strip(),
                        line -> value(line.substring(line.indexOf('=') + 1).strip()),
                        (earlier, later) -> later));
    }

    private static String value(String raw) {
        boolean quoted = raw.length() >= 2
                && (raw.startsWith("\"") && raw.endsWith("\"") || raw.startsWith("'") && raw.endsWith("'"));
        if (quoted) {
            return raw.substring(1, raw.length() - 1);
        }
        int comment = raw.indexOf(" #");
        return comment >= 0 ? raw.substring(0, comment).strip() : raw;
    }
}
