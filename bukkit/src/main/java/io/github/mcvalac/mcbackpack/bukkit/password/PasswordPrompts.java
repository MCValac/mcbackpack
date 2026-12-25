package io.github.mcvalac.mcbackpack.bukkit.password;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * The players asked for a password, each with what to do with their next chat message. Used from
 * the chat thread and from every region thread at once.
 */
public final class PasswordPrompts {

    /** How long a player has to type. */
    public static final Duration LIFETIME = Duration.ofSeconds(60);

    private final Map<UUID, Prompt> prompts = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    /** Creates the prompts. */
    public PasswordPrompts() {
        this(System::nanoTime);
    }

    PasswordPrompts(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Starts waiting for the next chat message of a player. It replaces a prompt that is open.
     *
     * @param player The player.
     * @param typed  Gets the message, on the chat thread.
     */
    void open(UUID player, Consumer<String> typed) {
        prompts.put(player, new Prompt(typed, clock.getAsLong(), new AtomicBoolean()));
    }

    /**
     * Gets the prompt of a player, also one whose time is over: what they type now may still be a password.
     *
     * @param player The player.
     * @return The prompt, or null when the player was not asked.
     */
    public Prompt get(UUID player) {
        return prompts.get(player);
    }

    /**
     * Ends the prompt of a player.
     *
     * @param player The player.
     */
    public void end(UUID player) {
        prompts.remove(player);
    }

    /**
     * Checks if a player is asked for a password.
     *
     * @param player The player.
     * @return True while the player has time to type.
     */
    public boolean isWaiting(UUID player) {
        Prompt prompt = prompts.get(player);
        return prompt != null && !hasEnded(prompt);
    }

    /**
     * Checks if the time of a prompt is over.
     *
     * @param prompt The prompt.
     * @return True when the player typed too late.
     */
    public boolean hasEnded(Prompt prompt) {
        return clock.getAsLong() - prompt.askedAt() > LIFETIME.toNanos();
    }

    /**
     * One question.
     *
     * @param typed    Gets the message.
     * @param askedAt  When it was asked.
     * @param answered Whether the player already typed, which ends the question once.
     */
    public record Prompt(Consumer<String> typed, long askedAt, AtomicBoolean answered) {
    }
}
