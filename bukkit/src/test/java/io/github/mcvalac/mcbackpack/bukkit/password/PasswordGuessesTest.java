package io.github.mcvalac.mcbackpack.bukkit.password;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PasswordGuessesTest {

    private long now;
    private final PasswordGuesses guesses = new PasswordGuesses(() -> now);

    private long take(UUID player, String backpack) {
        return guesses.take(player, backpack).toSeconds();
    }

    @Test
    void everyWrongGuessAfterFiveWaitsTwiceAsLong() {
        for (int i = 0; i < 5; i++) {
            assertEquals(0, take(UUID.randomUUID(), "a"), "several accounts share the limit of a backpack");
        }
        UUID player = UUID.randomUUID();
        assertEquals(30, take(player, "a"));
        now += Duration.ofSeconds(30).toNanos();
        assertEquals(0, take(player, "a"));
        assertEquals(60, take(player, "a"));
        assertEquals(0, take(player, "b"), "another backpack");
    }

    @Test
    void aPlayerIsLimitedOverAllBackpacksUntilThePasswordIsRight() {
        UUID player = UUID.randomUUID();
        for (int i = 0; i < 5; i++) {
            assertEquals(0, take(player, "pack " + i));
        }
        assertEquals(30, take(player, "other"));
        guesses.right(player, "other");
        assertEquals(0, take(player, "other"));
    }
}
