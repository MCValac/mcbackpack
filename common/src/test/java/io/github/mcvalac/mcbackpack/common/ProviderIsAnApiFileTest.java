package io.github.mcvalac.mcbackpack.common;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertFalse;

/** Keeps {@link MCBackpackProvider} an API file: it delegates and holds no logic. */
class ProviderIsAnApiFileTest {

    private static final Pattern LOGIC = Pattern.compile(
            "for \\(|while \\(|\\.stream\\(\\)|synchronized|new Thread|static [^;(]*\\binstance\\b");

    @Test
    void theProviderHoldsNoLogic() throws IOException {
        String source = Files.readString(
                Path.of("src/main/java/io/github/mcvalac/mcbackpack/common/MCBackpackProvider.java"));
        assertFalse(LOGIC.matcher(source).find(), "Logic belongs in a class next to the provider.");
    }
}
