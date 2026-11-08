package io.github.mcvalac.mcbackpack.common.account;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * The active-identity lookup MCIdentity provides, kept free of any MCIdentity type so
 * MCBackpack never compiles against it.
 */
public interface IdentitySource {

    /**
     * Reports whether MCIdentity can answer lookups right now.
     *
     * @return True once MCIdentity's database is ready.
     */
    boolean isAvailable();

    /**
     * Looks up the identity a player has equipped.
     *
     * @param playerUuid The player.
     * @return A future holding the identity UUID, or empty when the player has none or the
     *         lookup failed; it never completes exceptionally.
     */
    CompletableFuture<Optional<UUID>> activeIdentity(UUID playerUuid);
}
