package io.github.mcvalac.mcbackpack.bukkit.manager;

import io.github.mcvalac.mcbackpack.api.model.BackpackData;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The players asked for a backpack password, each with the backpack they want to open. Used
 * from the chat thread and from every region thread at once.
 */
public class PasswordInputManager {

    private final Map<UUID, BackpackData> pending = new ConcurrentHashMap<>();

    /**
     * Records that a player was asked for a password.
     *
     * @param playerUuid The player.
     * @param data       The backpack they want to open.
     */
    public void addPending(UUID playerUuid, BackpackData data) {
        pending.put(playerUuid, data);
    }

    /**
     * Gets the backpack a player was asked a password for.
     *
     * @param playerUuid The player.
     * @return The backpack, or null when the player was not asked.
     */
    public BackpackData getPending(UUID playerUuid) {
        return pending.get(playerUuid);
    }

    /**
     * Ends the prompt of a player.
     *
     * @param playerUuid The player.
     * @return True for the one caller that ended it, so two right answers in a row open the
     *         backpack once.
     */
    public boolean removePending(UUID playerUuid) {
        return pending.remove(playerUuid) != null;
    }

    /**
     * Checks if a player was asked for a password.
     *
     * @param playerUuid The player.
     * @return True while the prompt is open.
     */
    public boolean isPending(UUID playerUuid) {
        return pending.containsKey(playerUuid);
    }
}
