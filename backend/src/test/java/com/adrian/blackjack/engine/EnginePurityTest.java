package com.adrian.blackjack.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The engine is pure Java: no Spring, no persistence, no I/O, and no dependency on the outer packages. */
class EnginePurityTest {

    private static final Path ENGINE_SOURCES = Path.of("src/main/java/com/adrian/blackjack/engine");

    private static final List<String> FORBIDDEN = List.of(
            "org.springframework",
            "jakarta.",
            "javax.",
            "java.sql",
            "java.net",
            "java.nio.file",
            "com.adrian.blackjack.round",
            "com.adrian.blackjack.player",
            "com.adrian.blackjack.api");

    @Test
    void engineSourcesUseNoFrameworkOrIo() throws IOException {
        List<Path> sources;
        try (Stream<Path> files = Files.walk(ENGINE_SOURCES)) {
            sources = files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.getFileName().toString().equals("package-info.java"))
                    .toList();
        }
        assertThat(sources).as("engine sources found (otherwise this test proves nothing)").isNotEmpty();

        for (Path source : sources) {
            String code = Files.readString(source);
            for (String forbidden : FORBIDDEN) {
                assertThat(code).as("%s must not reference %s", source.getFileName(), forbidden)
                        .doesNotContain(forbidden);
            }
        }
    }
}
