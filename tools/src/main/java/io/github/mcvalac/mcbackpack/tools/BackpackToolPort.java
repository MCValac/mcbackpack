package io.github.mcvalac.mcbackpack.tools;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * What the tools need from the running server, implemented by the bukkit module so this
 * module stays free of platform types. Every future completes normally or exceptionally;
 * the tools turn an exceptional one into an error answer.
 */
public interface BackpackToolPort {

    /**
     * Reports whether a player is online.
     *
     * @param playerUuid The player.
     * @return A future holding true when the player is online.
     */
    CompletableFuture<Boolean> isOnlinePlayer(UUID playerUuid);

    /**
     * Gives an online player a new backpack.
     *
     * @param playerName The player's name.
     * @param size       The number of slots.
     * @return A future holding the answer; a refusal starts with {@code Error:}.
     */
    CompletableFuture<String> give(String playerName, int size);

    /**
     * Summarizes the backpacks a player's account owns, oldest first.
     *
     * @param playerUuid The player.
     * @param limit      The most backpacks to return.
     * @return A future holding the summaries.
     */
    CompletableFuture<List<BackpackSummary>> ownedBackpacks(UUID playerUuid, int limit);

    /**
     * Summarizes the backpack in a player's main hand.
     *
     * @param playerUuid The player.
     * @return A future holding the summary, or empty when the player holds no initialized
     *         backpack.
     */
    CompletableFuture<Optional<BackpackSummary>> heldBackpack(UUID playerUuid);
}
