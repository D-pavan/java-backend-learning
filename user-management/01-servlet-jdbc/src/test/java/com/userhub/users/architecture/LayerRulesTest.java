package com.userhub.users.architecture;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayerRulesTest {

    private static final Path MAIN = Path.of("src/main/java/com/userhub/users");
    private static final String REPOSITORY_IMPORT = "import com.userhub.users.repository.";

    @Test
    void onlyServicesUseRepositories() throws IOException {
        List<String> violations;
        try (Stream<Path> files = Files.walk(MAIN)) {
            violations = files
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !isAllowed(MAIN.relativize(p)))
                    .filter(LayerRulesTest::importsARepository)
                    .map(p -> MAIN.relativize(p).toString())
                    .sorted()
                    .toList();
        }
        assertEquals(List.of(), violations, "only service/ may use repositories; call a service instead");
    }

    private static boolean isAllowed(Path relative) {
        String path = relative.toString().replace('\\', '/');
        return path.startsWith("service/") || path.startsWith("repository/") || path.equals("config/AppContext.java");
    }

    private static boolean importsARepository(Path file) {
        try (Stream<String> lines = Files.lines(file)) {
            return lines.anyMatch(line -> line.startsWith(REPOSITORY_IMPORT));
        } catch (IOException e) {
            throw new IllegalStateException("can't read " + file, e);
        }
    }
}
