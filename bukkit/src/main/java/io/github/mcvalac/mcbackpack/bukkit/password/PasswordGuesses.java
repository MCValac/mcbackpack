package io.github.mcvalac.mcbackpack.bukkit.password;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/**
 * Slows down password guessing, for each player and for each backpack: after five wrong passwords
 * every further one makes the next guess wait twice as long, from 30 seconds up to an hour.
 */
public final class PasswordGuesses {

    private static final int FREE_GUESSES = 5;
    private static final long FIRST_WAIT = Duration.ofSeconds(30).toNanos();
    private static final long LONGEST_WAIT = Duration.ofHours(1).toNanos();
    private static final long FORGET_AFTER = Duration.ofDays(1).toNanos();

    private final Map<String, Guesses> wrong = new HashMap<>();
    private final LongSupplier clock;

    /** Creates the limit. */
    public PasswordGuesses() {
        this(System::nanoTime);
    }

    PasswordGuesses(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Asks for one guess. It counts as wrong until {@link #right}, so guesses sent at once count too.
     *
     * @param player   Who guesses.
     * @param backpack The backpack.
     * @return How long to wait; zero when the guess may be checked now.
     */
    public synchronized Duration take(UUID player, String backpack) {
        long now = clock.getAsLong();
        wrong.values().removeIf(guesses -> now - guesses.last() > FORGET_AFTER);
        long wait = Math.max(waitOf(player.toString(), now), waitOf(backpack, now));
        if (wait > 0) {
            return Duration.ofNanos(wait);
        }
        count(player.toString(), now);
        count(backpack, now);
        return Duration.ZERO;
    }

    /**
     * Forgets the wrong guesses after the right password.
     *
     * @param player   Who knew it.
     * @param backpack The backpack.
     */
    public synchronized void right(UUID player, String backpack) {
        wrong.remove(player.toString());
        wrong.remove(backpack);
    }

    private void count(String key, long now) {
        wrong.merge(key, new Guesses(1, now), (old, one) -> new Guesses(old.count() + 1, now));
    }

    private long waitOf(String key, long now) {
        Guesses guesses = wrong.get(key);
        if (guesses == null || guesses.count() < FREE_GUESSES) {
            return 0;
        }
        int doubled = Math.min(guesses.count() - FREE_GUESSES, 20);
        return Math.min(FIRST_WAIT << doubled, LONGEST_WAIT) - (now - guesses.last());
    }

    private record Guesses(int count, long last) {
    }
}
