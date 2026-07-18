package io.github.mcvalac.mcbackpack.bukkit.integration;

import io.github.mcoriax.mcidentity.common.MCIdentityProvider;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * Optional integration bridge to the <a href="https://github.com/MCOriax/mcidentity">MCIdentity</a>
 * plugin.
 * <p>
 * MCIdentity is declared {@code compileOnly} in the build and {@code softdepend} in each
 * platform's {@code plugin.yml}: it is supplied by the server at runtime only when installed.
 * Because this class references MCIdentity types directly, callers <strong>must</strong> confirm
 * {@link MCIdentityHook#isPresent()} before touching any method here — otherwise the referenced
 * classes will be missing and a {@link NoClassDefFoundError} is thrown.
 * </p>
 * <p>
 * The methods below only <em>read</em> MCIdentity state, so enabling the integration never
 * mutates a player's identity. A backpack plugin can use the active identity UUID to scope
 * backpacks per identity, or the active profession to gate who may create or open backpacks.
 * </p>
 */
public final class MCIdentitySupport {

    private MCIdentitySupport() {
    }

    /**
     * @return {@code true} if MCIdentity is present and its database is initialized and ready
     *         to answer queries.
     */
    public static boolean isReady() {
        return MCIdentityHook.isPresent() && MCIdentityProvider.hasDatabase();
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
        if (!isReady()) {
            return Optional.empty();
        }
        return MCIdentityProvider.instance.getActiveProfession(player.getUniqueId());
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
    public static java.util.concurrent.CompletableFuture<Optional<UUID>> activeIdentity(Player player) {
        if (!isReady()) {
            return java.util.concurrent.CompletableFuture.completedFuture(Optional.empty());
        }
        return MCIdentityProvider.instance.getActiveIdentity(player.getUniqueId());
    }
}
