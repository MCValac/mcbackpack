package io.github.mcvalac.mcbackpack.bukkit.integration;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

/**
 * Optional integration bridge to the <a href="https://github.com/MCOriax/mcidentity-professions">MCIdentityProfessions</a>
 * plugin.
 * <p>
 * MCIdentityProfessions is a <strong>soft dependency</strong>: it is declared {@code softdepend} in the
 * engine's {@code plugin.yml} and supplied by the server at runtime only when installed. This
 * class references no MCIdentityProfessions type at compile time — every call is dispatched through
 * {@link MCIdentityBridge}, which resolves MCIdentityProfessions reflectively through that plugin's own
 * classloader. MCIdentityProfessions therefore does not appear in MCBackpack's build at all, and calling
 * any method here is safe whether or not MCIdentityProfessions is installed.
 * </p>
 * <p>
 * The methods below only <em>read</em> MCIdentityProfessions state, so enabling the integration never
 * mutates a player's profession. A server can use the active profession to gate who may
 * create or open backpacks. Backpacks themselves belong to the player account, whatever
 * profession is worn.
 * </p>
 */
public final class MCIdentitySupport {

    /** The resolved binding to MCIdentityProfessions, cached after the first successful lookup. */
    private static volatile MCIdentityBridge bridge;

    /** Set once binding has been attempted and failed, so the attempt is not repeated. */
    private static volatile boolean bindingFailed;

    private MCIdentitySupport() {
    }

    /**
     * @return {@code true} if MCIdentityProfessions is enabled and has registered its provider.
     */
    public static boolean isReady() {
        MCIdentityBridge resolved = bridge();
        return resolved != null && resolved.isReady();
    }

    /**
     * Resolves the system code of the profession the player is currently playing as.
     * <p>
     * Synchronous and RAM-only (it reads MCIdentityProfessions's active-session cache), so it is safe to
     * call on hot paths such as a command or interaction check. Returns an empty optional when
     * MCIdentityProfessions is not ready or the player wears no profession.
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
     * Returns the reflective binding to MCIdentityProfessions, resolving it on first use.
     * <p>
     * A missing plugin is not cached: MCIdentityProfessions may simply not be installed, and a later call
     * re-checks cheaply. A binding that resolves and fails <em>is</em> cached as failed, so an
     * incompatible MCIdentityProfessions release is reported once rather than probed on every lookup.
     * </p>
     *
     * @return the bound bridge, or {@code null} when MCIdentityProfessions is unavailable.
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

            bridge = MCIdentityBridge.resolve(corePlugin, Bukkit.getServicesManager(), Bukkit.getLogger()).orElse(null);
            bindingFailed = bridge == null;
            return bridge;
        }
    }
}
