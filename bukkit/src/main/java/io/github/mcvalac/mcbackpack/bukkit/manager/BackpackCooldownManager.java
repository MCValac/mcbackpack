package io.github.mcvalac.mcbackpack.bukkit.manager;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Makes a player wait after closing a backpack before opening one again.
 */
public class BackpackCooldownManager {

    private final Map<UUID, Long> lastClosed = new ConcurrentHashMap<>();
    private final long cooldownMillis;

    /**
     * Creates the cooldown.
     *
     * @param cooldown How long a player waits.
     */
    public BackpackCooldownManager(Duration cooldown) {
        this.cooldownMillis = cooldown.toMillis();
    }

    /**
     * Starts the wait of a player who closed a backpack.
     *
     * @param playerUuid The player.
     */
    public void markClosed(UUID playerUuid) {
        lastClosed.put(playerUuid, System.currentTimeMillis());
    }

    /**
     * Gets how long a player still has to wait.
     *
     * @param playerUuid The player.
     * @return The milliseconds left; 0 when they may open a backpack.
     */
    public long getRemainingMillis(UUID playerUuid) {
        Long last = lastClosed.get(playerUuid);
        return last == null ? 0 : Math.max(0, cooldownMillis - (System.currentTimeMillis() - last));
    }
}
