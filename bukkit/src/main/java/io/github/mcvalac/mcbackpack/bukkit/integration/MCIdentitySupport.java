package io.github.mcvalac.mcbackpack.bukkit.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Optional integration bridge to the <a href="https://github.com/MCOriax/mcidentity">MCIdentity</a>
 * plugin.
 * <p>
 * MCIdentity is a <strong>soft dependency</strong>: it is declared {@code softdepend} in the
 * engine's {@code plugin.yml} and supplied by the server at runtime only when installed. This
 * class references no MCIdentity type at compile time — every call is dispatched through
 * {@link MCIdentityBridge}, which resolves MCIdentity reflectively through that plugin's own
 * classloader. MCIdentity therefore does not appear in MCBackpack's build at all, and calling
 * any method here is safe whether or not MCIdentity is installed.
 * </p>
 * <p>
 * The methods below only <em>read</em> MCIdentity state, so enabling the integration never
 * mutates a player's identity. A backpack plugin can use the active identity UUID to scope
 * backpacks per identity, or the active profession to gate who may create or open backpacks.
 * </p>
 */
public final class MCIdentitySupport {

    /** The resolved binding to MCIdentity, cached after the first successful lookup. */
    private static volatile MCIdentityBridge bridge;

    /** Set once binding has been attempted and failed, so the attempt is not repeated. */
    private static volatile boolean bindingFailed;

    private MCIdentitySupport() {
    }

    /**
     * @return {@code true} if MCIdentity is present and its database is initialized and ready
     *         to answer queries.
     */
    public static boolean isReady() {
        MCIdentityBridge resolved = bridge();
        return resolved != null && resolved.isReady();
    }

    /**
     * Resolves the system code of the profession the player is currently playing as.
     * <p>
     * Synchronous and RAM-only (it reads MCIdentity's active-session cache), so it is safe to
     * call on hot paths such as a command or interaction check. Returns an empty optional when
     * MCIdentity is not ready or the player has no active identity cached.
     * </p>
     *
     * @param player the player to look up
     * @return the active profession system code, lower-cased, or empty
     */
    public static Optional<String> activeProfession(Player player) {
        MCIdentityBridge resolved = bridge();
        if (player == null || resolved == null || !resolved.isReady()) {
            return Optional.empty();
        }
        return resolved.activeProfession(player.getUniqueId());
    }

    /**
     * Resolves the UUID of the identity the player is currently playing as.
     * <p>
     * Backends key their per-identity data by this UUID (see the MCIdentity API guide: each
     * identity is a separate account). Asynchronous, matching MCIdentity's storage contract.
     * </p>
     *
     * @param player the player to look up
     * @return a future of the active identity UUID, or empty when unavailable
     */
    public static CompletableFuture<Optional<UUID>> activeIdentity(Player player) {
        MCIdentityBridge resolved = bridge();
        if (player == null || resolved == null || !resolved.isReady()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return resolved.activeIdentity(player.getUniqueId());
    }

    /**
     * Resolves the UUID of the identity a player, named by UUID, is currently playing as.
     *
     * @param playerUuid the player to look up
     * @return a future of the active identity UUID, or empty when unavailable
     */
    public static CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid) {
        MCIdentityBridge resolved = bridge();
        if (playerUuid == null || resolved == null || !resolved.isReady()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return resolved.activeIdentity(playerUuid);
    }

    /**
     * Returns the reflective binding to MCIdentity, resolving it on first use.
     * <p>
     * A missing plugin is not cached: MCIdentity may simply not be installed, and a later call
     * re-checks cheaply. A binding that resolves and fails <em>is</em> cached as failed, so an
     * incompatible MCIdentity release is reported once rather than probed on every lookup.
     * </p>
     *
     * @return the bound bridge, or {@code null} when MCIdentity is unavailable.
     */
    private static MCIdentityBridge bridge() {
        MCIdentityBridge current = bridge;
        if (current != null || bindingFailed) {
            return current;
        }

        synchronized (MCIdentitySupport.class) {
            if (bridge != null || bindingFailed) {
                return bridge;
            }

            Plugin corePlugin = Bukkit.getPluginManager().getPlugin(MCIdentityHook.PLUGIN_NAME);
            if (corePlugin == null) {
                return null;
            }

            bridge = MCIdentityBridge.resolve(corePlugin, Bukkit.getLogger()).orElse(null);
            bindingFailed = bridge == null;
            return bridge;
        }
    }
}
